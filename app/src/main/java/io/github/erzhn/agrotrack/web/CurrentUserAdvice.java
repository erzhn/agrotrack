package io.github.erzhn.agrotrack.web;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Добавляет {@code currentUser} во все страницы, чтобы не повторять это в каждом методе. */
@ControllerAdvice(annotations = Controller.class)
class CurrentUserAdvice {

    @ModelAttribute("currentUser")
    CurrentUser currentUser(Authentication authentication) {
        // На странице входа ещё никто не вошёл, тогда authentication равен null.
        return authentication == null ? null : CurrentUser.from(authentication);
    }
}
