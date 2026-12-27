package io.github.erzhn.agrotrack.identity;

import io.github.erzhn.agrotrack.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class LoginAndRolesTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void anonymousIsSentToLoginPage() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void loginPageIsOpenForEveryone() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Войти")));
    }

    @Test
    void healthIsOpenForEveryone() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void loginIgnoresLetterCase() throws Exception {
        mvc.perform(formLogin("/login").user("Admin").password("admin-test-password"))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withUsername("admin"));
    }

    @Test
    void adminOpensAdminPage() throws Exception {
        MockHttpSession session = logIn("admin", "admin-test-password");

        mvc.perform(get("/vehicles/new").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Новая машина")));
    }

    @Test
    void dispatcherIsForbiddenToOpenAdminPage() throws Exception {
        MockHttpSession session = logIn("dispatcher", "dispatcher-test-password");

        mvc.perform(get("/vehicles/new").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void dispatcherDoesNotSeeAdminButtons() throws Exception {
        MockHttpSession session = logIn("dispatcher", "dispatcher-test-password");

        mvc.perform(get("/vehicles").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Диспетчер")))
                .andExpect(content().string(not(containsString("Добавить машину"))));
    }

    @Test
    void loginWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/login")
                        .param("username", "admin")
                        .param("password", "admin-test-password"))
                .andExpect(status().isForbidden())
                .andExpect(unauthenticated());
    }

    @Test
    void logoutEndsSession() throws Exception {
        mvc.perform(logout())
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());
    }

    private MockHttpSession logIn(String login, String password) throws Exception {
        return (MockHttpSession) mvc.perform(formLogin("/login").user(login).password(password))
                .andExpect(authenticated().withUsername(login))
                .andReturn()
                .getRequest()
                .getSession();
    }
}
