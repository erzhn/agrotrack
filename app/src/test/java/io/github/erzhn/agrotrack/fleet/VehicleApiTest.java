package io.github.erzhn.agrotrack.fleet;

import io.github.erzhn.agrotrack.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static io.github.erzhn.agrotrack.fleet.FleetTestData.tracker;
import static io.github.erzhn.agrotrack.fleet.FleetTestData.vehicle;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Transactional откатывает изменения после каждого теста, поэтому тесты не мешают друг другу. */
@IntegrationTest
@Transactional
@WithMockUser(username = "admin", roles = "ADMIN")
class VehicleApiTest {

    private static final String URL = "/api/v1/vehicles";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private VehicleService vehicles;

    @Autowired
    private TrackerService trackers;

    @Test
    void adminCreatesVehicle() throws Exception {
        create("Трактор 1", "01 kg 123 abc", 40)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.plateNumber").value("01KG123ABC"))
                .andExpect(jsonPath("$.status").value("WAITING_FOR_DATA"));
    }

    @Test
    void samePlateIsRejectedEvenWithSpacesAndSmallLetters() throws Exception {
        vehicles.create(vehicle("Трактор 1", "01KG123ABC"));

        create("Трактор 2", "01 kg 123 abc", 40)
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.field").value("plateNumber"));
    }

    @Test
    void plateOfArchivedVehicleStaysTaken() throws Exception {
        VehicleView old = vehicles.create(vehicle("Трактор 1", "01KG123ABC"));
        vehicles.archive(old.id());

        create("Трактор 2", "01KG123ABC", 40)
                .andExpect(status().isConflict());
    }

    @Test
    void wrongFieldsAreListedInAnswer() throws Exception {
        create(" ", "01KG123ABC", 121)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Введите название"))
                .andExpect(jsonPath("$.errors.speedLimitKmh").value("От 5 до 120 км/ч"))
                .andExpect(jsonPath("$.errors.plateNumber").doesNotExist());
    }

    @Test
    void vehicleKeepsItsOwnPlateWhenEdited() throws Exception {
        VehicleView saved = vehicles.create(vehicle("Трактор 1", "01KG123ABC"));

        mvc.perform(put(URL + "/" + saved.id()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Трактор синий", "01KG123ABC", 35)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Трактор синий"))
                .andExpect(jsonPath("$.speedLimitKmh").value(35));
    }

    @Test
    void archivedVehicleLeavesListAndFreesTracker() throws Exception {
        VehicleView saved = vehicles.create(vehicle("Трактор архивный", "01KG123ABC"));
        trackers.create(tracker("SN-1", saved.id()));

        mvc.perform(post(URL + "/" + saved.id() + "/archive").with(csrf()))
                .andExpect(status().isNoContent());

        assertThat(vehicles.search(false, "архивный")).isEmpty();
        assertThat(vehicles.search(true, "архивный")).hasSize(1);
        assertThat(trackers.findAll()).singleElement()
                .satisfies(tracker -> assertThat(tracker.vehicleId()).isNull());
    }

    @Test
    void archivedVehicleCannotBeEdited() throws Exception {
        VehicleView saved = vehicles.create(vehicle("Трактор 1", "01KG123ABC"));
        vehicles.archive(saved.id());

        mvc.perform(put(URL + "/" + saved.id()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Трактор 2", "01KG123ABC", 40)))
                .andExpect(status().isConflict());
    }

    @Test
    void searchFindsPartOfNameOrPlate() throws Exception {
        vehicles.create(vehicle("Комбайн Восток", "01KG111AAA"));
        vehicles.create(vehicle("Трактор Запад", "01KG222BBB"));

        mvc.perform(get(URL).param("query", "ВОСТ"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Комбайн Восток"));
        mvc.perform(get(URL).param("query", "222b"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Трактор Запад"));
        // Знак процента ищем как обычный символ, а не как «что угодно».
        mvc.perform(get(URL).param("query", "%"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unknownVehicleGivesNotFound() throws Exception {
        mvc.perform(post(URL + "/999999/archive").with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    @WithMockUser(username = "dispatcher", roles = "DISPATCHER")
    void dispatcherOnlyReads() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isOk());

        create("Трактор 1", "01KG123ABC", 40).andExpect(status().isForbidden());
    }

    @Test
    @WithAnonymousUser
    void anonymousGets401InsteadOfLoginPage() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    private ResultActions create(String name, String plateNumber, int speedLimit) throws Exception {
        return mvc.perform(post(URL).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(name, plateNumber, speedLimit)));
    }

    private static String json(String name, String plateNumber, int speedLimit) {
        return """
                {"name": "%s", "type": "TRACTOR", "plateNumber": "%s", "speedLimitKmh": %d}
                """.formatted(name, plateNumber, speedLimit);
    }
}
