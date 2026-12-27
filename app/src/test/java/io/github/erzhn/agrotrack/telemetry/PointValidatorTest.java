package io.github.erzhn.agrotrack.telemetry;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import io.github.erzhn.agrotrack.telemetry.TelemetryRequest.PointRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class PointValidatorTest {

    private static final Instant NOW = Instant.parse("2026-12-25T08:00:00Z");

    private final PointValidator validator = new PointValidator(
            new TelemetryProperties(Duration.ofMinutes(2), Duration.ofDays(30), 200, 150, Duration.ofSeconds(5)),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @ParameterizedTest
    @CsvSource({
            "42.95, 74.3, 8.4",
            "42.95, 74.3, ",
            "-90, -180, 0",
            "90, 180, 200",
            "0, 74.3, 10",
    })
    void goodPointIsAccepted(Double lat, Double lon, Double speed) {
        assertThat(validator.findProblem(point(NOW, lat, lon, speed))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "90.1, 74.3, 10, LATITUDE_OUT_OF_RANGE",
            "NaN, 74.3, 10, LATITUDE_OUT_OF_RANGE",
            "42.95, -180.1, 10, LONGITUDE_OUT_OF_RANGE",
            "0, 0, 10, ZERO_COORDINATES",
            "42.95, 74.3, 200.1, SPEED_OUT_OF_RANGE",
            "42.95, 74.3, -1, SPEED_OUT_OF_RANGE",
            ", 74.3, 10, COORDINATES_ARE_MISSING",
            "42.95, , 10, COORDINATES_ARE_MISSING",
    })
    void badPointIsRejected(Double lat, Double lon, Double speed, RejectReason reason) {
        assertThat(validator.findProblem(point(NOW, lat, lon, speed))).contains(reason);
    }

    @Test
    void timeLimitsAreChecked() {
        assertThat(problemAt(NOW.plusSeconds(120))).isNull();
        assertThat(problemAt(NOW.plusSeconds(121))).isEqualTo(RejectReason.TIME_IN_FUTURE);
        assertThat(problemAt(NOW.minus(Duration.ofDays(30)))).isNull();
        assertThat(problemAt(NOW.minus(Duration.ofDays(30)).minusSeconds(1))).isEqualTo(RejectReason.TIME_TOO_OLD);
        assertThat(problemAt(null)).isEqualTo(RejectReason.TIME_IS_MISSING);
    }

    @Test
    void emptyPointIsRejected() {
        assertThat(validator.findProblem(null)).contains(RejectReason.POINT_IS_EMPTY);
    }

    private RejectReason problemAt(Instant time) {
        return validator.findProblem(point(time, 42.95, 74.3, 10.0)).orElse(null);
    }

    private static PointRequest point(Instant time, Double lat, Double lon, Double speed) {
        return new PointRequest(time, lat, lon, speed, null);
    }
}
