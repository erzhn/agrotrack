package io.github.erzhn.agrotrack.identity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Две учётные записи из переменных окружения. Если значение не задано,
 * приложение не запустится и назовёт поле, которое нужно заполнить.
 */
@Validated
@ConfigurationProperties("agrotrack.users")
record InitialUsersProperties(@NotNull @Valid Account admin, @NotNull @Valid Account dispatcher) {

    /** Верхняя граница 72: BCrypt не принимает пароль длиннее 72 байт. */
    record Account(
            @NotBlank @Size(max = 50) String login,
            @NotBlank @Size(min = 8, max = 72) String password) {

        /** Без этого метода record напечатал бы пароль в журнал. */
        @Override
        public String toString() {
            return "Account[login=" + login + "]";
        }
    }
}
