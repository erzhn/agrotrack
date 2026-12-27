package io.github.erzhn.agrotrack.fleet;

import io.github.erzhn.agrotrack.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static io.github.erzhn.agrotrack.fleet.FleetTestData.tracker;
import static io.github.erzhn.agrotrack.fleet.FleetTestData.vehicle;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@Transactional
@WithMockUser(username = "admin", roles = "ADMIN")
class FleetPagesTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private VehicleService vehicles;

    @Autowired
    private TrackerService trackers;

    @Test
    void adminAddsVehicleThroughForm() throws Exception {
        mvc.perform(post("/vehicles").with(csrf())
                        .param("name", "Комбайн 7")
                        .param("type", "COMBINE")
                        .param("plateNumber", "01KG777AAA")
                        .param("speedLimitKmh", "25"))
                .andExpect(redirectedUrl("/vehicles"));

        mvc.perform(get("/vehicles"))
                .andExpect(content().string(containsString("Комбайн 7")))
                .andExpect(content().string(containsString("Ожидает данных")));
    }

    @Test
    void formKeepsInputAndExplainsErrors() throws Exception {
        vehicles.create(vehicle("Трактор 1", "01KG123ABC"));

        mvc.perform(post("/vehicles").with(csrf())
                        .param("name", "Трактор 2")
                        .param("type", "TRACTOR")
                        .param("plateNumber", "01KG123ABC")
                        .param("speedLimitKmh", "40"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Такой госномер уже есть у машины «Трактор 1»")))
                .andExpect(content().string(containsString("Трактор 2")));

        mvc.perform(post("/vehicles").with(csrf()).param("speedLimitKmh", "быстро"))
                .andExpect(content().string(containsString("Введите название")))
                .andExpect(content().string(containsString("Введите целое число")));
    }

    @Test
    void editFormIsFilledWithSavedData() throws Exception {
        long id = vehicles.create(vehicle("Трактор 1", "01KG123ABC")).id();

        String page = mvc.perform(get("/vehicles/{id}/edit", id))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page).contains("Изменить машину", "value=\"01KG123ABC\"");
        assertThat(page).containsPattern("<option value=\"TRACTOR\" selected=\"selected\">Трактор</option>");
    }

    @Test
    void editOfArchivedVehicleReturnsToList() throws Exception {
        long id = vehicles.create(vehicle("Трактор 1", "01KG123ABC")).id();
        vehicles.archive(id);

        mvc.perform(get("/vehicles/{id}/edit", id)).andExpect(redirectedUrl("/vehicles"));
    }

    @Test
    void unknownVehicleGivesNotFound() throws Exception {
        mvc.perform(get("/vehicles/999999/edit")).andExpect(status().isNotFound());
    }

    @Test
    void keyIsShownOnlyOnce() throws Exception {
        MvcResult created = mvc.perform(post("/trackers").with(csrf()).param("serialNumber", "SN-1"))
                .andExpect(redirectedUrl("/trackers/key"))
                .andReturn();
        IssuedKey issued = (IssuedKey) created.getFlashMap().get("issued");

        mvc.perform(get("/trackers/key").flashAttrs(created.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(issued.key())));

        // Второй раз показать нечего: возвращаемся к списку.
        mvc.perform(get("/trackers/key")).andExpect(redirectedUrl("/trackers"));
        mvc.perform(get("/trackers"))
                .andExpect(content().string(containsString("SN-1")))
                .andExpect(content().string(not(containsString(issued.key()))));
    }

    @Test
    void trackerFormOffersOnlyFreeVehicles() throws Exception {
        long busy = vehicles.create(vehicle("Трактор занятый", "01KG111AAA")).id();
        vehicles.create(vehicle("Трактор свободный", "01KG222BBB"));
        trackers.create(tracker("SN-1", busy));

        mvc.perform(get("/trackers/new"))
                .andExpect(content().string(containsString("Трактор свободный")))
                .andExpect(content().string(not(containsString("Трактор занятый"))));
    }

    @Test
    @WithMockUser(username = "dispatcher", roles = "DISPATCHER")
    void dispatcherSeesListsWithoutActions() throws Exception {
        long id = vehicles.create(vehicle("Трактор 1", "01KG123ABC")).id();
        trackers.create(tracker("SN-1", id));

        mvc.perform(get("/vehicles"))
                .andExpect(content().string(containsString("Трактор 1")))
                .andExpect(content().string(not(containsString("В архив<"))));
        mvc.perform(get("/trackers"))
                .andExpect(content().string(containsString("SN-1")))
                .andExpect(content().string(not(containsString("Новый ключ"))));
        mvc.perform(post("/vehicles/{id}/archive", id).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/trackers/key")).andExpect(status().isForbidden());
    }
}
