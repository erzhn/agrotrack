package io.github.erzhn.agrotrack.fleet;

/** Машина в том виде, в каком её видят страница и REST. */
public record VehicleView(long id, String name, VehicleType type, String plateNumber, int speedLimitKmh,
        VehicleStatus status, String trackerSerialNumber) {

    static VehicleView of(Vehicle vehicle, VehicleStatus status, String trackerSerialNumber) {
        return new VehicleView(vehicle.getId(), vehicle.getName(), vehicle.getType(), vehicle.getPlateNumber(),
                vehicle.getSpeedLimitKmh(), status, trackerSerialNumber);
    }

    public boolean archived() {
        return status == VehicleStatus.ARCHIVED;
    }
}
