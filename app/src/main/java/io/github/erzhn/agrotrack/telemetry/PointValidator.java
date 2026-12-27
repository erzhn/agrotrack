package io.github.erzhn.agrotrack.telemetry;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import io.github.erzhn.agrotrack.telemetry.TelemetryRequest.PointRequest;
import org.springframework.stereotype.Component;

/** Проверяет одну точку. Пустой результат: точка верная. */
@Component
class PointValidator {

    private final TelemetryProperties properties;
    private final Clock clock;

    PointValidator(TelemetryProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    Optional<RejectReason> findProblem(PointRequest point) {
        if (point == null) {
            return Optional.of(RejectReason.POINT_IS_EMPTY);
        }
        if (point.recordedAt() == null) {
            return Optional.of(RejectReason.TIME_IS_MISSING);
        }
        Instant now = clock.instant();
        if (point.recordedAt().isAfter(now.plus(properties.maxFuture()))) {
            return Optional.of(RejectReason.TIME_IN_FUTURE);
        }
        if (point.recordedAt().isBefore(now.minus(properties.maxAge()))) {
            return Optional.of(RejectReason.TIME_TOO_OLD);
        }
        if (point.lat() == null || point.lon() == null) {
            return Optional.of(RejectReason.COORDINATES_ARE_MISSING);
        }
        if (isOutside(point.lat(), -90, 90)) {
            return Optional.of(RejectReason.LATITUDE_OUT_OF_RANGE);
        }
        if (isOutside(point.lon(), -180, 180)) {
            return Optional.of(RejectReason.LONGITUDE_OUT_OF_RANGE);
        }
        if (point.lat() == 0 && point.lon() == 0) {
            return Optional.of(RejectReason.ZERO_COORDINATES);
        }
        if (point.speedKmh() != null && isOutside(point.speedKmh(), 0, properties.maxSpeedKmh())) {
            return Optional.of(RejectReason.SPEED_OUT_OF_RANGE);
        }
        return Optional.empty();
    }

    /** Записано через «не внутри», чтобы отклонить и NaN: любое сравнение с ним даёт false. */
    private static boolean isOutside(double value, double min, double max) {
        return !(value >= min && value <= max);
    }
}
