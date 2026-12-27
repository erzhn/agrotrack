package io.github.erzhn.agrotrack.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class PageController {

    @GetMapping("/login")
    String login() {
        return "login";
    }

    @GetMapping("/")
    String map() {
        return "map";
    }

    @GetMapping("/admin")
    String admin() {
        return "admin";
    }
}
