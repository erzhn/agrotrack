package io.github.erzhn.agrotrack.fleet;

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
@RequestMapping("/vehicles")
class VehiclePageController {

    private static final String LIST = "redirect:/vehicles";

    private final VehicleService vehicles;

    VehiclePageController(VehicleService vehicles) {
        this.vehicles = vehicles;
    }

    @ModelAttribute("types")
    VehicleType[] types() {
        return VehicleType.values();
    }

    @GetMapping
    String list(@RequestParam(defaultValue = "false") boolean archived,
            @RequestParam(defaultValue = "") String query, Model model) {
        model.addAttribute("vehicles", vehicles.search(archived, query));
        model.addAttribute("archived", archived);
        model.addAttribute("query", query);
        return "fleet/vehicles";
    }

    @GetMapping("/new")
    String createForm(Model model) {
        model.addAttribute("form", new VehicleForm());
        return "fleet/vehicle-form";
    }

    @GetMapping("/{id}/edit")
    String editForm(@PathVariable long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("form", vehicles.getForm(id));
        } catch (ConflictException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return LIST;
        }
        model.addAttribute("vehicleId", id);
        return "fleet/vehicle-form";
    }

    @PostMapping
    String create(@Valid @ModelAttribute("form") VehicleForm form, BindingResult errors,
            RedirectAttributes redirect) {
        return save(errors, redirect, "Машина добавлена", () -> vehicles.create(form));
    }

    @PostMapping("/{id}")
    String update(@PathVariable long id, @Valid @ModelAttribute("form") VehicleForm form, BindingResult errors,
            Model model, RedirectAttributes redirect) {
        model.addAttribute("vehicleId", id);
        return save(errors, redirect, "Изменения сохранены", () -> vehicles.update(id, form));
    }

    @PostMapping("/{id}/archive")
    String archive(@PathVariable long id, RedirectAttributes redirect) {
        try {
            vehicles.archive(id);
            redirect.addFlashAttribute("message", "Машина в архиве, её трекер свободен");
        } catch (ConflictException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return LIST;
    }

    /** При ошибке снова показывает форму с введёнными данными и подсказкой у нужного поля. */
    private String save(BindingResult errors, RedirectAttributes redirect, String message, Runnable action) {
        if (!errors.hasErrors()) {
            try {
                action.run();
                redirect.addFlashAttribute("message", message);
                return LIST;
            } catch (ConflictException e) {
                if (errors.getFieldType(e.getField()) == null) {
                    errors.reject("conflict", e.getMessage());
                } else {
                    errors.rejectValue(e.getField(), "conflict", e.getMessage());
                }
            }
        }
        return "fleet/vehicle-form";
    }
}
