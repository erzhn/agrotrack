package io.github.erzhn.agrotrack.fleet;

/** Трекер для страницы и REST. Ни ключа, ни хеша здесь нет. */
public record TrackerView(long id, String serialNumber, boolean active, Long vehicleId, String vehicleName) {

    static TrackerView of(Tracker tracker) {
        Vehicle vehicle = tracker.getVehicle();
        return new TrackerView(tracker.getId(), tracker.getSerialNumber(), tracker.isActive(),
                vehicle == null ? null : vehicle.getId(),
                vehicle == null ? null : vehicle.getName());
    }
}
