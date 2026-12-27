package io.github.erzhn.agrotrack.simulator;

import java.time.Duration;
import java.time.Instant;
import java.util.Random;

/** Движение одной машины: едет по маршруту, меняет скорость, иногда останавливается. */
final class Machine {

    private static final double STOP_CHANCE = 0.01;
    /** GPS ошибается на несколько метров даже у стоящей машины. */
    private static final double NOISE_METERS = 2;

    private final Route route;
    private final double minSpeedKmh;
    private final double maxSpeedKmh;
    private final Random random;

    private double passedMeters;
    private Duration stopLeft = Duration.ZERO;

    Machine(Route route, double minSpeedKmh, double maxSpeedKmh, Random random) {
        this.route = route;
        this.minSpeedKmh = minSpeedKmh;
        this.maxSpeedKmh = maxSpeedKmh;
        this.random = random;
        this.passedMeters = random.nextDouble() * route.lengthMeters();
    }

    /** Те же номера и типы, что у демо-машин в приложении: 1–10, 11–16, 17–20, 21–25. */
    static Machine demo(int number, Random random) {
        double lat = 42.95 + (number - 1) / 5 * 0.03;
        double lon = 74.30 + (number - 1) % 5 * 0.05;
        if (number <= 10) {
            return new Machine(Route.field(lat, lon, 900, 20, 12), 8, 13, random);
        }
        if (number <= 16) {
            return new Machine(Route.field(lat, lon, 800, 24, 7), 4, 8, random);
        }
        if (number <= 20) {
            return new Machine(Route.field(lat, lon, 1000, 16, 24), 10, 17, random);
        }
        return new Machine(Route.road(42.94 + (number - 21) * 0.005, 74.28, 22_000, 14_000), 35, 55, random);
    }

    /** Проходит столько времени, и машина сообщает, где она. */
    SimPoint move(Duration time, Instant recordedAt) {
        double speed = 0;
        if (!stopLeft.isZero()) {
            stopLeft = stopLeft.compareTo(time) > 0 ? stopLeft.minus(time) : Duration.ZERO;
        } else if (random.nextDouble() < STOP_CHANCE) {
            stopLeft = Duration.ofSeconds(random.nextInt(60, 420));
        } else {
            speed = random.nextDouble(minSpeedKmh, maxSpeedKmh);
            passedMeters += speed / 3.6 * time.toMillis() / 1000;
        }
        Route.Place place = route.at(passedMeters);
        return new SimPoint(recordedAt, place.lat() + noise(), place.lon() + noise(), speed, place.heading(), true);
    }

    private double noise() {
        return random.nextGaussian() * NOISE_METERS / Route.METERS_PER_DEGREE;
    }
}
