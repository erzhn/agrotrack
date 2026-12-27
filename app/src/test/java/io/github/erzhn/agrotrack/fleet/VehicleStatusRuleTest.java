package io.github.erzhn.agrotrack.fleet;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VehicleStatusRuleTest {

    private static final Instant NOW = Instant.parse("2026-12-25T08:00:00Z");

    private final VehicleStatusRule rule = new VehicleStatusRule(
            new VehicleStatusRule.Properties(Duration.ofMinutes(5), 3), Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void statusDependsOnSpeed() {
        assertThat(status(0, 3.0)).isEqualTo(VehicleStatus.MOVING);
        assertThat(status(0, 2.9)).isEqualTo(VehicleStatus.STOPPED);
        assertThat(status(0, null)).isEqualTo(VehicleStatus.STOPPED);
    }

    @Test
    void silenceMeansNoConnection() {
        assertThat(status(300, 10.0)).isEqualTo(VehicleStatus.MOVING);
        assertThat(status(301, 10.0)).isEqualTo(VehicleStatus.NO_CONNECTION);
    }

    @Test
    void vehicleWithoutDataWaits() {
        assertThat(rule.of(false, null)).isEqualTo(VehicleStatus.WAITING_FOR_DATA);
    }

    @Test
    void archiveIsStrongerThanAnyData() {
        assertThat(rule.of(true, new VehicleActivity(NOW, 10.0))).isEqualTo(VehicleStatus.ARCHIVED);
    }

    private VehicleStatus status(int secondsAgo, Double speed) {
        return rule.of(false, new VehicleActivity(NOW.minusSeconds(secondsAgo), speed));
    }
}
