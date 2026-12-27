package io.github.erzhn.agrotrack.fleet;

/** Короткие заготовки машин и трекеров для тестов. */
final class FleetTestData {

    private FleetTestData() {
    }

    static VehicleForm vehicle(String name, String plateNumber) {
        VehicleForm form = new VehicleForm();
        form.setName(name);
        form.setType(VehicleType.TRACTOR);
        form.setPlateNumber(plateNumber);
        form.setSpeedLimitKmh(40);
        return form;
    }

    static TrackerForm tracker(String serialNumber, Long vehicleId) {
        TrackerForm form = new TrackerForm();
        form.setSerialNumber(serialNumber);
        form.setVehicleId(vehicleId);
        return form;
    }
}
