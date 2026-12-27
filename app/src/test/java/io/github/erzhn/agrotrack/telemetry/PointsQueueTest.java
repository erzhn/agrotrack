package io.github.erzhn.agrotrack.telemetry;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import io.github.erzhn.agrotrack.IntegrationTest;
import io.github.erzhn.agrotrack.fleet.FleetFixture;
import io.github.erzhn.agrotrack.fleet.FleetFixture.Unit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static io.github.erzhn.agrotrack.telemetry.TelemetryTestData.TODAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** Что бывает, когда обработка сообщения падает. */
@IntegrationTest
class PointsQueueTest {

    private static final TransientDataAccessResourceException FAILURE =
            new TransientDataAccessResourceException("База не отвечает");

    @Autowired
    private PointsPublisher publisher;

    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext context;

    /** Настоящий объект, но отдельные вызовы можно заставить падать. */
    @MockitoSpyBean
    private VehicleStateRepository states;

    private TelemetryTestData data;
    private Unit unit;

    @BeforeEach
    void createVehicleWithTracker() {
        data = new TelemetryTestData(jdbc);
        data.clean();
        unit = new FleetFixture(context).createUnit("Трактор 1", "01KG123ABC", "SN-1");
    }

    @AfterEach
    void clean() {
        data.clean();
    }

    @Test
    void temporaryFailureIsRetried() {
        doThrow(FAILURE).doThrow(FAILURE).doCallRealMethod().when(states).save(anyLong(), any(), any());

        publisher.publish(message(TODAY));

        await().untilAsserted(() -> assertThat(data.countPoints()).isEqualTo(1));
        verify(states, times(3)).save(anyLong(), any(), any());
        assertThat(deadLetter(200)).isNull();
    }

    @Test
    void hopelessMessageGoesToDeadLettersAndDoesNotBlockOthers() {
        doThrow(FAILURE).when(states).save(anyLong(), argThat(point -> isAt(point, TODAY)), any());

        publisher.publish(message(TODAY));
        publisher.publish(message(TODAY.plusSeconds(5)));

        assertThat(deadLetter(10_000)).isNotNull();
        await().untilAsserted(() -> assertThat(data.countPoints()).isEqualTo(1));
        // Точку упавшего сообщения откатила транзакция: сохранилось только следующее.
        assertThat(data.lastPositionTime(unit.vehicleId())).isEqualTo(TODAY.plusSeconds(5));
        verify(states, times(4)).save(anyLong(), argThat(point -> isAt(point, TODAY)), any());
    }

    @Test
    void unreadableMessageGoesToDeadLettersAtOnce() {
        rabbit.send("", QueueConfig.POINTS, MessageBuilder.withBody("не JSON".getBytes(StandardCharsets.UTF_8))
                .setContentType("application/json").build());

        Message dead = deadLetter(10_000);

        assertThat(dead).isNotNull();
        assertThat(new String(dead.getBody(), StandardCharsets.UTF_8)).isEqualTo("не JSON");
    }

    private Message deadLetter(long waitMillis) {
        return rabbit.receive(QueueConfig.DEAD_LETTERS, waitMillis);
    }

    private PointsMessage message(Instant time) {
        return new PointsMessage(unit.trackerId(), unit.vehicleId(), Instant.now(),
                List.of(new Point(time, 42.95, 74.30, 10.0, 90.0)));
    }

    private static boolean isAt(Point point, Instant time) {
        return point != null && point.recordedAt().equals(time);
    }
}
