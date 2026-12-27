package io.github.erzhn.agrotrack.fleet;

import java.util.List;

import io.github.erzhn.agrotrack.common.ConflictException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/trackers")
class TrackerPageController {

    private static final String LIST = "redirect:/trackers";
    private static final String KEY = "redirect:/trackers/key";

    private final TrackerService trackers;
    private final VehicleService vehicles;

    TrackerPageController(TrackerService trackers, VehicleService vehicles) {
        this.trackers = trackers;
        this.vehicles = vehicles;
    }

    @ModelAttribute("freeVehicles")
    List<VehicleView> freeVehicles() {
        return vehicles.findWithoutTracker();
    }

    @GetMapping
    String list(Model model) {
        model.addAttribute("trackers", trackers.findAll());
        return "fleet/trackers";
    }

    @GetMapping("/new")
    String createForm(Model model) {
        model.addAttribute("form", new TrackerForm());
        return "fleet/tracker-form";
    }

    @PostMapping
    String create(@Valid @ModelAttribute("form") TrackerForm form, BindingResult errors,
            RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return "fleet/tracker-form";
        }
        try {
            redirect.addFlashAttribute("issued", trackers.create(form));
            return KEY;
        } catch (ConflictException e) {
            errors.rejectValue(e.getField(), "conflict", e.getMessage());
            return "fleet/tracker-form";
        }
    }

    /**
     * Ключ приходит сюда из предыдущего запроса через flash-атрибут: он живёт ровно до одного показа.
     * После обновления страницы ключа уже нет, и мы возвращаемся к списку.
     */
    @GetMapping("/key")
    String key(Model model) {
        return model.containsAttribute("issued") ? "fleet/tracker-key" : LIST;
    }

    @PostMapping("/{id}/rotate-key")
    String rotateKey(@PathVariable long id, RedirectAttributes redirect) {
        redirect.addFlashAttribute("issued", trackers.rotateKey(id));
        return KEY;
    }

    @PostMapping("/{id}/status")
    String setStatus(@PathVariable long id, @RequestParam boolean active, RedirectAttributes redirect) {
        trackers.setActive(id, active);
        redirect.addFlashAttribute("message", active ? "Трекер включён" : "Трекер выключен");
        return LIST;
    }

    @PostMapping("/{id}/vehicle")
    String assignVehicle(@PathVariable long id, @RequestParam(required = false) Long vehicleId,
            RedirectAttributes redirect) {
        try {
            trackers.assignVehicle(id, vehicleId);
            redirect.addFlashAttribute("message", vehicleId == null ? "Трекер отвязан" : "Трекер привязан к машине");
        } catch (ConflictException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return LIST;
    }
}
