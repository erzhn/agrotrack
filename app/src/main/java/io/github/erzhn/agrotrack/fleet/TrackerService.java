package io.github.erzhn.agrotrack.fleet;

import java.util.List;

import io.github.erzhn.agrotrack.common.ConflictException;
import io.github.erzhn.agrotrack.common.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TrackerService {

    private static final Logger log = LoggerFactory.getLogger(TrackerService.class);

    private final TrackerRepository trackers;
    private final VehicleRepository vehicles;

    TrackerService(TrackerRepository trackers, VehicleRepository vehicles) {
        this.trackers = trackers;
        this.vehicles = vehicles;
    }

    @Transactional(readOnly = true)
    public List<TrackerView> findAll() {
        return trackers.findAllWithVehicles().stream().map(TrackerView::of).toList();
    }

    @Transactional
    public IssuedKey create(TrackerForm form) {
        String serialNumber = form.getSerialNumber().trim();
        if (trackers.existsBySerialNumber(serialNumber)) {
            throw new ConflictException("serialNumber", "Трекер с таким номером уже есть");
        }
        TrackerKey key = TrackerKey.generate();
        Tracker tracker = new Tracker(serialNumber, key);
        if (form.getVehicleId() != null) {
            tracker.attachTo(getFreeVehicle(form.getVehicleId()));
        }
        try {
            trackers.saveAndFlush(tracker);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("serialNumber", "Номер трекера или машина уже заняты");
        }
        return new IssuedKey(TrackerView.of(tracker), key.value());
    }

    @Transactional
    public IssuedKey rotateKey(long id) {
        Tracker tracker = get(id);
        TrackerKey key = TrackerKey.generate();
        tracker.replaceKey(key);
        log.info("Трекеру {} выдан новый ключ", tracker.getSerialNumber());
        return new IssuedKey(TrackerView.of(tracker), key.value());
    }

    @Transactional
    public TrackerView setActive(long id, boolean active) {
        Tracker tracker = get(id);
        tracker.setActive(active);
        return TrackerView.of(tracker);
    }

    /** @param vehicleId новая машина или {@code null}, чтобы отвязать трекер */
    @Transactional
    public TrackerView assignVehicle(long id, Long vehicleId) {
        Tracker tracker = get(id);
        Vehicle current = tracker.getVehicle();
        if (vehicleId == null) {
            tracker.detach();
        } else if (current == null || !current.getId().equals(vehicleId)) {
            tracker.attachTo(getFreeVehicle(vehicleId));
        }
        try {
            trackers.saveAndFlush(tracker);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("vehicleId", "У этой машины уже есть трекер");
        }
        return TrackerView.of(tracker);
    }

    private Tracker get(long id) {
        return trackers.findById(id).orElseThrow(() -> new NotFoundException("Трекер не найден"));
    }

    private Vehicle getFreeVehicle(long vehicleId) {
        Vehicle vehicle = vehicles.findById(vehicleId)
                .orElseThrow(() -> new ConflictException("vehicleId", "Такой машины нет"));
        if (vehicle.isArchived()) {
            throw new ConflictException("vehicleId", "Машина в архиве");
        }
        if (trackers.findByVehicleId(vehicleId).isPresent()) {
            throw new ConflictException("vehicleId", "У этой машины уже есть трекер");
        }
        return vehicle;
    }
}
