package io.github.erzhn.agrotrack.fleet;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import io.github.erzhn.agrotrack.common.ConflictException;
import io.github.erzhn.agrotrack.common.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class VehicleService {

    private final VehicleRepository vehicles;
    private final TrackerRepository trackers;

    VehicleService(VehicleRepository vehicles, TrackerRepository trackers) {
        this.vehicles = vehicles;
        this.trackers = trackers;
    }

    @Transactional(readOnly = true)
    public List<VehicleView> search(boolean archived, String text) {
        String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        // Номера трекеров берём одним запросом и подставляем к машинам.
        Map<Long, String> serialNumbers = trackers.findAllWithVehicles().stream()
                .filter(tracker -> tracker.getVehicle() != null)
                .collect(Collectors.toMap(tracker -> tracker.getVehicle().getId(), Tracker::getSerialNumber));

        return vehicles.search(archived, query).stream()
                .map(vehicle -> VehicleView.of(vehicle, serialNumbers.get(vehicle.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VehicleView> findWithoutTracker() {
        return vehicles.findWithoutTracker().stream()
                .map(vehicle -> VehicleView.of(vehicle, null))
                .toList();
    }

    @Transactional(readOnly = true)
    public VehicleForm getForm(long id) {
        return new VehicleForm(getInUse(id));
    }

    @Transactional
    public VehicleView create(VehicleForm form) {
        requireFreePlate(form.getPlateNumber(), null);
        return save(new Vehicle(form));
    }

    @Transactional
    public VehicleView update(long id, VehicleForm form) {
        Vehicle vehicle = getInUse(id);
        requireFreePlate(form.getPlateNumber(), id);
        vehicle.update(form);
        return save(vehicle);
    }

    /** Машина уходит из работы, а её трекер освобождается для другой. История остаётся. */
    @Transactional
    public void archive(long id) {
        Vehicle vehicle = getInUse(id);
        trackers.findByVehicleId(id).ifPresent(Tracker::detach);
        vehicle.archive();
    }

    private Vehicle getInUse(long id) {
        Vehicle vehicle = vehicles.findById(id)
                .orElseThrow(() -> new NotFoundException("Машина не найдена"));
        if (vehicle.isArchived()) {
            throw new ConflictException("id", "Машина в архиве, изменить её нельзя");
        }
        return vehicle;
    }

    private void requireFreePlate(String plateNumber, Long ownId) {
        vehicles.findByPlateNumber(Vehicle.normalizePlate(plateNumber))
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw new ConflictException("plateNumber", "Такой госномер уже есть у машины «"
                            + other.getName() + "»" + (other.isArchived() ? " (в архиве)" : ""));
                });
    }

    /** Если двое одновременно ввели один номер, проверку пройдут оба, а второго остановит база. */
    private VehicleView save(Vehicle vehicle) {
        try {
            Vehicle saved = vehicles.saveAndFlush(vehicle);
            String serialNumber = trackers.findByVehicleId(saved.getId())
                    .map(Tracker::getSerialNumber).orElse(null);
            return VehicleView.of(saved, serialNumber);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("plateNumber", "Такой госномер уже есть");
        }
    }
}
