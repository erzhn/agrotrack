package io.github.erzhn.agrotrack.telemetry;

import java.time.Duration;
import java.time.Instant;

import io.github.erzhn.agrotrack.common.Geo;

/** Проверенная точка: где машина была и когда. Скорость и курс трекер может не прислать. */
record Point(Instant recordedAt, double lat, double lon, Double speedKmh, Double heading) {

    double distanceMetersTo(Point other) {
        return Geo.distanceMeters(lat, lon, other.lat, other.lon);
    }

    /** С какой скоростью пришлось бы ехать до другой точки. */
    double speedKmhTo(Point other) {
        double seconds = Duration.between(recordedAt, other.recordedAt).abs().toMillis() / 1000.0;
        double meters = distanceMetersTo(other);
        if (seconds == 0) {
            return meters == 0 ? 0 : Double.POSITIVE_INFINITY;
        }
        return meters / seconds * 3.6;
    }

    Point withSpeed(double newSpeedKmh) {
        return new Point(recordedAt, lat, lon, newSpeedKmh, heading);
    }
}
