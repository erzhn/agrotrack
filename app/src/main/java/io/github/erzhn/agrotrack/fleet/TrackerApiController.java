package io.github.erzhn.agrotrack.fleet;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trackers")
class TrackerApiController {

    record StatusRequest(@NotNull(message = "Укажите active: true или false") Boolean active) {
    }

    /** {@code null} отвязывает трекер от машины. */
    record VehicleRequest(Long vehicleId) {
    }

    private final TrackerService trackers;

    TrackerApiController(TrackerService trackers) {
        this.trackers = trackers;
    }

    @GetMapping
    List<TrackerView> list() {
        return trackers.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    IssuedKey create(@Valid @RequestBody TrackerForm form) {
        return trackers.create(form);
    }

    @PostMapping("/{id}/rotate-key")
    IssuedKey rotateKey(@PathVariable long id) {
        return trackers.rotateKey(id);
    }

    @PutMapping("/{id}/status")
    TrackerView setStatus(@PathVariable long id, @Valid @RequestBody StatusRequest request) {
        return trackers.setActive(id, request.active());
    }

    @PutMapping("/{id}/vehicle")
    TrackerView assignVehicle(@PathVariable long id, @RequestBody VehicleRequest request) {
        return trackers.assignVehicle(id, request.vehicleId());
    }
}
