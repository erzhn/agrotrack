package io.github.erzhn.agrotrack.web;

import org.springframework.security.core.Authentication;

/** Кто сейчас вошёл: нужно шапке страницы. */
public record CurrentUser(String login, boolean admin) {

    static CurrentUser from(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        return new CurrentUser(authentication.getName(), admin);
    }

    public String roleTitle() {
        return admin ? "Администратор" : "Диспетчер";
    }
}
