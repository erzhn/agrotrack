package io.github.erzhn.agrotrack.fleet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Демо-режим: если задан DEMO_KEY_SEED, при запуске создаёт 25 вымышленных машин с трекерами. */
@Component
class DemoFleetCreator implements ApplicationRunner {

    static final int SIZE = 25;
    private static final int MIN_SEED_LENGTH = 16;
    private static final Logger log = LoggerFactory.getLogger(DemoFleetCreator.class);

    private final String seed;
    private final VehicleRepository vehicles;
    private final TrackerRepository trackers;

    DemoFleetCreator(@Value("${agrotrack.demo.key-seed}") String seed, VehicleRepository vehicles,
            TrackerRepository trackers) {
        this.seed = seed;
        this.vehicles = vehicles;
        this.trackers = trackers;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (seed.isBlank()) {
            return;
        }
        if (seed.length() < MIN_SEED_LENGTH) {
            throw new IllegalStateException("DEMO_KEY_SEED короче " + MIN_SEED_LENGTH + " символов");
        }
        DemoKeys keys = new DemoKeys(seed);
        for (int number = 1; number <= SIZE; number++) {
            prepare(number, keys.key(number));
        }
        log.warn("Включён демо-режим: {} вымышленных машин. На настоящем сервере оставьте DEMO_KEY_SEED пустым", SIZE);
    }

    private void prepare(int number, TrackerKey key) {
        String serialNumber = "DEMO-%02d".formatted(number);
        Tracker tracker = trackers.findBySerialNumber(serialNumber).orElse(null);
        if (tracker == null) {
            tracker = new Tracker(serialNumber, key);
            tracker.attachTo(vehicles.save(new Vehicle(vehicle(number))));
            trackers.save(tracker);
        } else if (!key.matches(tracker.getKeyHash())) {
            // Секрет в .env поменяли: выдаём ключи по новому.
            tracker.replaceKey(key);
        }
    }

    /** Симулятор делит машины по типам в том же порядке: 1–10, 11–16, 17–20, 21–25. */
    private static VehicleForm vehicle(int number) {
        VehicleForm form = new VehicleForm();
        if (number <= 10) {
            fill(form, VehicleType.TRACTOR, number, 15);
        } else if (number <= 16) {
            fill(form, VehicleType.COMBINE, number - 10, 10);
        } else if (number <= 20) {
            fill(form, VehicleType.SPRAYER, number - 16, 20);
        } else {
            fill(form, VehicleType.TRUCK, number - 20, 60);
        }
        form.setPlateNumber("DEMO%02d".formatted(number));
        return form;
    }

    private static void fill(VehicleForm form, VehicleType type, int numberInType, int speedLimit) {
        form.setType(type);
        form.setName(type.getTitle() + " " + numberInType);
        form.setSpeedLimitKmh(speedLimit);
    }
}
