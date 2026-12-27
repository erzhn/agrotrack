package io.github.erzhn.agrotrack.fleet;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/vehicles")
class VehicleApiController {

    private final VehicleService vehicles;

    VehicleApiController(VehicleService vehicles) {
        this.vehicles = vehicles;
    }

    @GetMapping
    List<VehicleView> list(@RequestParam(defaultValue = "false") boolean archived,
            @RequestParam(defaultValue = "") String query) {
        return vehicles.search(archived, query);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    VehicleView create(@Valid @RequestBody VehicleForm form) {
        return vehicles.create(form);
    }

    @PutMapping("/{id}")
    VehicleView update(@PathVariable long id, @Valid @RequestBody VehicleForm form) {
        return vehicles.update(id, form);
    }

    @PostMapping("/{id}/archive")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void archive(@PathVariable long id) {
        vehicles.archive(id);
    }
}
