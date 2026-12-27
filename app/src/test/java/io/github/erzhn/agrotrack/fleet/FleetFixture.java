package io.github.erzhn.agrotrack.fleet;

import org.springframework.context.ApplicationContext;

/** Готовый парк для тестов других пакетов: сервисы fleet снаружи не видны, и это правильно. */
public final class FleetFixture {

    /** Машина с трекером и его ключ. */
    public record Unit(long vehicleId, long trackerId, String key) {
    }

    private final VehicleService vehicles;
    private final TrackerService trackers;

    public FleetFixture(ApplicationContext context) {
        this.vehicles = context.getBean(VehicleService.class);
        this.trackers = context.getBean(TrackerService.class);
    }

    public Unit createUnit(String name, String plateNumber, String serialNumber) {
        long vehicleId = vehicles.create(FleetTestData.vehicle(name, plateNumber)).id();
        IssuedKey issued = trackers.create(FleetTestData.tracker(serialNumber, vehicleId));
        return new Unit(vehicleId, issued.tracker().id(), issued.key());
    }

    public void turnOff(Unit unit) {
        trackers.setActive(unit.trackerId(), false);
    }

    public void detach(Unit unit) {
        trackers.assignVehicle(unit.trackerId(), null);
    }

    public VehicleStatus statusOf(Unit unit) {
        return vehicles.search(false, "").stream()
                .filter(vehicle -> vehicle.id() == unit.vehicleId())
                .findFirst().orElseThrow().status();
    }
}
