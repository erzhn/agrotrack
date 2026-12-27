package io.github.erzhn.agrotrack.fleet;

import java.util.Map;

import com.jayway.jsonpath.JsonPath;
import io.github.erzhn.agrotrack.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static io.github.erzhn.agrotrack.fleet.FleetTestData.tracker;
import static io.github.erzhn.agrotrack.fleet.FleetTestData.vehicle;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@Transactional
@WithMockUser(username = "admin", roles = "ADMIN")
class TrackerApiTest {

    private static final String URL = "/api/v1/trackers";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TrackerService trackers;

    @Autowired
    private VehicleService vehicles;

    @Autowired
    private TrackerAuthenticator authenticator;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void createdTrackerGetsWorkingKey() throws Exception {
        String answer = mvc.perform(post(URL).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serialNumber\": \"SN-1\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String key = JsonPath.read(answer, "$.key");
        assertThat(authenticator.authenticate(key)).get()
                .extracting(TrackerView::serialNumber).isEqualTo("SN-1");
    }

    @Test
    void databaseStoresHashButNotKey() {
        String key = trackers.create(tracker("SN-1", null)).key();
        String secret = TrackerKey.parse(key).orElseThrow().secret();

        Map<String, Object> row = jdbc.queryForMap("select * from trackers where serial_number = 'SN-1'");

        assertThat(row.toString()).doesNotContain(secret);
        assertThat((String) row.get("key_hash")).hasSize(64);
    }

    @Test
    void listDoesNotShowKeys() throws Exception {
        IssuedKey issued = trackers.create(tracker("SN-1", null));
        TrackerKey key = TrackerKey.parse(issued.key()).orElseThrow();

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SN-1")))
                .andExpect(content().string(not(containsString(key.secret()))))
                .andExpect(content().string(not(containsString(key.hash()))));
    }

    @Test
    void oldKeyStopsWorkingAfterRotation() throws Exception {
        IssuedKey issued = trackers.create(tracker("SN-1", null));

        String answer = mvc.perform(post(URL + "/" + issued.tracker().id() + "/rotate-key").with(csrf()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String newKey = JsonPath.read(answer, "$.key");
        assertThat(authenticator.authenticate(issued.key())).isEmpty();
        assertThat(authenticator.authenticate(newKey)).isPresent();
    }

    @Test
    void wrongSecretIsRejected() {
        String key = trackers.create(tracker("SN-1", null)).key();

        assertThat(authenticator.authenticate(key + "x")).isEmpty();
        assertThat(authenticator.authenticate(null)).isEmpty();
    }

    @Test
    void vehicleHasOnlyOneTracker() throws Exception {
        long vehicleId = vehicles.create(vehicle("Трактор 1", "01KG123ABC")).id();
        trackers.create(tracker("SN-1", vehicleId));
        long second = trackers.create(tracker("SN-2", null)).tracker().id();

        assign(second, String.valueOf(vehicleId), 409);
    }

    @Test
    void trackerMovesToAnotherVehicleAndCanBeDetached() throws Exception {
        long first = vehicles.create(vehicle("Трактор 1", "01KG111AAA")).id();
        long second = vehicles.create(vehicle("Трактор 2", "01KG222BBB")).id();
        long trackerId = trackers.create(tracker("SN-1", first)).tracker().id();

        assign(trackerId, String.valueOf(second), 200);
        assertThat(vehicles.findWithoutTracker()).extracting(VehicleView::id)
                .contains(first).doesNotContain(second);

        assign(trackerId, "null", 200);
        assertThat(vehicles.findWithoutTracker()).extracting(VehicleView::id).contains(first, second);
    }

    @Test
    void archivedVehicleDoesNotAcceptTracker() throws Exception {
        long vehicleId = vehicles.create(vehicle("Трактор 1", "01KG123ABC")).id();
        vehicles.archive(vehicleId);
        long trackerId = trackers.create(tracker("SN-1", null)).tracker().id();

        assign(trackerId, String.valueOf(vehicleId), 409);
    }

    @Test
    void trackerIsTurnedOff() throws Exception {
        IssuedKey issued = trackers.create(tracker("SN-1", null));

        mvc.perform(put(URL + "/" + issued.tracker().id() + "/status").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        assertThat(authenticator.authenticate(issued.key())).get()
                .extracting(TrackerView::active).isEqualTo(false);
    }

    @Test
    @WithMockUser(username = "dispatcher", roles = "DISPATCHER")
    void dispatcherCannotRotateKey() throws Exception {
        IssuedKey issued = trackers.create(tracker("SN-1", null));

        mvc.perform(post(URL + "/" + issued.tracker().id() + "/rotate-key").with(csrf()))
                .andExpect(status().isForbidden());

        assertThat(authenticator.authenticate(issued.key())).isPresent();
    }

    private void assign(long trackerId, String vehicleId, int expectedStatus) throws Exception {
        mvc.perform(put(URL + "/" + trackerId + "/vehicle").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\": " + vehicleId + "}"))
                .andExpect(status().is(expectedStatus));
    }
}
