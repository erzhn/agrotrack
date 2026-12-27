package io.github.erzhn.agrotrack.telemetry;

import java.time.Instant;
import java.util.Collections;

import io.github.erzhn.agrotrack.IntegrationTest;
import io.github.erzhn.agrotrack.fleet.FleetFixture;
import io.github.erzhn.agrotrack.fleet.FleetFixture.Unit;
import io.github.erzhn.agrotrack.fleet.VehicleStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static io.github.erzhn.agrotrack.telemetry.TelemetryTestData.TODAY;
import static io.github.erzhn.agrotrack.telemetry.TelemetryTestData.batch;
import static io.github.erzhn.agrotrack.telemetry.TelemetryTestData.point;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Полный путь точки: запрос, настоящая очередь, настоящая база.
 * Transactional здесь нельзя: обработчик очереди работает в другом потоке и не увидел бы незавершённую транзакцию.
 */
@IntegrationTest
class TelemetryApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    private TelemetryTestData data;
    private FleetFixture fleet;
    private Unit unit;

    @BeforeEach
    void createVehicleWithTracker() {
        data = new TelemetryTestData(jdbc);
        data.clean();
        fleet = new FleetFixture(context);
        unit = fleet.createUnit("Трактор 1", "01KG123ABC", "SN-1");
    }

    @AfterEach
    void clean() {
        data.clean();
    }

    @Test
    void goodPointsAreStoredAndBadOnesAreListed() throws Exception {
        send(batch(point(TODAY, 42.95, 74.30), point(TODAY.plusSeconds(5), 0, 0), "null",
                point(TODAY.plusSeconds(10), 42.9501, 74.30)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.accepted").value(2))
                .andExpect(jsonPath("$.rejected", hasSize(2)))
                .andExpect(jsonPath("$.rejected[0].index").value(1))
                .andExpect(jsonPath("$.rejected[0].reason").value("ZERO_COORDINATES"))
                .andExpect(jsonPath("$.rejected[1].reason").value("POINT_IS_EMPTY"));

        awaitPoints(2);
        assertThat(data.lastPositionTime(unit.vehicleId())).isEqualTo(TODAY.plusSeconds(10));
        // Долгота и широта не перепутаны местами.
        assertThat(jdbc.queryForObject("select ST_X(location) from vehicle_state", Double.class)).isEqualTo(74.30);
        assertThat(fleet.statusOf(unit)).isEqualTo(VehicleStatus.MOVING);
    }

    @Test
    void repeatedBatchDoesNotCreateDuplicates() throws Exception {
        String batch = batch(point(TODAY, 42.95, 74.30), point(TODAY.plusSeconds(5), 42.9501, 74.30));

        send(batch).andExpect(status().isAccepted());
        send(batch).andExpect(status().isAccepted());
        sendMarker(TODAY.plusSeconds(60));

        assertThat(data.countPoints()).isEqualTo(3);
    }

    @Test
    void latePointGoesToHistoryButDoesNotMoveVehicle() throws Exception {
        send(batch(point(TODAY, 42.95, 74.30)));
        send(batch(point(TODAY.plusSeconds(120), 42.952, 74.30)));
        send(batch(point(TODAY.plusSeconds(60), 42.951, 74.30)));

        awaitPoints(3);
        assertThat(data.lastPositionTime(unit.vehicleId())).isEqualTo(TODAY.plusSeconds(120));
    }

    @Test
    void jumpIsStoredButDoesNotMoveVehicle() throws Exception {
        send(batch(point(TODAY, 42.95, 74.30), point(TODAY.plusSeconds(5), 43.85, 74.30)));

        awaitPoints(2);
        assertThat(data.lastPositionTime(unit.vehicleId())).isEqualTo(TODAY);
    }

    @Test
    void vehicleMovesWhenNextBatchConfirmsNewPlace() throws Exception {
        send(batch(point(TODAY, 42.95, 74.30), point(TODAY.plusSeconds(5), 43.85, 74.30)));
        send(batch(point(TODAY.plusSeconds(10), 43.85, 74.30)));

        awaitPoints(3);
        assertThat(data.lastPositionTime(unit.vehicleId())).isEqualTo(TODAY.plusSeconds(10));
    }

    @Test
    void batchHasFrom1To500Points() throws Exception {
        String point = point(TODAY, 42.95, 74.30);

        send(batch()).andExpect(status().isBadRequest());
        send("{}").andExpect(status().isBadRequest());
        send(batch(Collections.nCopies(501, point).toArray(String[]::new))).andExpect(status().isBadRequest());
        send(batch(Collections.nCopies(500, point).toArray(String[]::new))).andExpect(status().isAccepted());
        // Все 500 точек на одно время: в базе остаётся одна.
        awaitPoints(1);
    }

    @Test
    void unreadableRequestIsRejected() throws Exception {
        send("не JSON").andExpect(status().isBadRequest());
        // Время без часового пояса: непонятно, по какому городу.
        send("{\"points\":[{\"recordedAt\":\"2026-12-25T08:00:00\",\"lat\":42.95,\"lon\":74.3}]}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void wrongKeyGets401() throws Exception {
        String batch = batch(point(TODAY, 42.95, 74.30));

        mvc.perform(post(TelemetrySecurityConfig.URL).contentType(MediaType.APPLICATION_JSON).content(batch))
                .andExpect(status().isUnauthorized());
        send(unit.key() + "x", batch).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void personCannotSendPointsInsteadOfTracker() throws Exception {
        mvc.perform(post(TelemetrySecurityConfig.URL).contentType(MediaType.APPLICATION_JSON)
                        .content(batch(point(TODAY, 42.95, 74.30))))
                .andExpect(status().is4xxClientError());
        assertThat(data.countPoints()).isZero();
    }

    @Test
    void trackerWithoutVehicleOrTurnedOffGets403() throws Exception {
        String batch = batch(point(TODAY, 42.95, 74.30));
        fleet.detach(unit);
        send(batch).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Трекер не привязан к машине"));

        fleet.turnOff(unit);
        send(batch).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Трекер выключен"));
    }

    private ResultActions send(String body) throws Exception {
        return send(unit.key(), body);
    }

    private ResultActions send(String key, String body) throws Exception {
        return mvc.perform(post(TelemetrySecurityConfig.URL)
                .header(TrackerKeyFilter.HEADER, key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    /** Очередь сохраняет порядок: раз последняя точка уже в базе, всё отправленное до неё тоже обработано. */
    private void sendMarker(Instant time) throws Exception {
        send(batch(point(time, 42.9502, 74.30)));
        await().until(() -> data.lastPositionTime(unit.vehicleId()).equals(time));
    }

    private void awaitPoints(int expected) {
        await().untilAsserted(() -> assertThat(data.countPoints()).isEqualTo(expected));
    }
}
