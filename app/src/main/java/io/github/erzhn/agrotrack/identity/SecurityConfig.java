package io.github.erzhn.agrotrack.identity;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

/** Правила доступа. Защита от CSRF включена по умолчанию, её не трогаем. */
@Configuration
class SecurityConfig {

    /** Смотреть технику и трекеры могут обе роли, менять только администратор. */
    private static final String[] FLEET = {
            "/vehicles/**", "/trackers/**", "/api/v1/vehicles/**", "/api/v1/trackers/**"
    };
    private static final String[] FLEET_FORMS = {
            "/vehicles/new", "/vehicles/*/edit", "/trackers/new", "/trackers/key"
    };

    @Bean
    SecurityFilterChain webSecurity(HttpSecurity http) throws Exception {
        String admin = Role.ADMIN.name();
        return http
                // Подходит первое совпавшее правило, поэтому порядок строк важен.
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/login", "/error", "/css/**", "/actuator/health").permitAll()
                        .requestMatchers(FLEET_FORMS).hasRole(admin)
                        .requestMatchers(HttpMethod.GET, FLEET).authenticated()
                        .requestMatchers(FLEET).hasRole(admin)
                        // Всё, что не перечислено выше, закрыто для тех, кто не вошёл.
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/"))
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout"))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(entryPoint()))
                .build();
    }

    /** Кто не вошёл: браузер отправляем на страницу входа, а программе отвечаем 401. */
    private static AuthenticationEntryPoint entryPoint() {
        AuthenticationEntryPoint loginPage = new LoginUrlAuthenticationEntryPoint("/login");
        AuthenticationEntryPoint unauthorized = new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED);
        return (request, response, exception) -> {
            boolean api = request.getRequestURI().startsWith("/api/");
            (api ? unauthorized : loginPage).commence(request, response, exception);
        };
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
