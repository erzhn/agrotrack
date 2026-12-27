package io.github.erzhn.agrotrack.telemetry;

import io.github.erzhn.agrotrack.fleet.TrackerAuthenticator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** Отдельный вход для трекеров: ключ вместо пароля, без сессии. */
@Configuration
class TelemetrySecurityConfig {

    static final String URL = "/api/v1/telemetry";

    /** Order(1): эта цепочка проверяется раньше общей, иначе трекеру пришлось бы входить через форму. */
    @Bean
    @Order(1)
    SecurityFilterChain trackerSecurity(HttpSecurity http, TrackerAuthenticator authenticator) throws Exception {
        return http
                .securityMatcher(URL)
                .authorizeHttpRequests(requests -> requests.anyRequest().hasRole("TRACKER"))
                .addFilterBefore(new TrackerKeyFilter(authenticator), UsernamePasswordAuthenticationFilter.class)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // CSRF опасен, когда браузер сам прикладывает cookie. Здесь cookie нет, ключ идёт в заголовке.
                .csrf(csrf -> csrf.disable())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .build();
    }
}
