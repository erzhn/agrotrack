package io.github.erzhn.agrotrack.telemetry;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class LastPositionRuleTest {

    private static final Instant START = Instant.parse("2026-12-25T10:00:00Z");
    /** Градус широты это примерно 111 км, поэтому +0.9 сдвигает точку на 100 км. */
    private static final double FAR = 0.9;

    private final LastPositionRule rule = new LastPositionRule(150);

    @Test
    void firstPointBecomesPosition() {
        assertThat(rule.findNewest(null, null, List.of(at(0, 0)))).contains(at(0, 0));
    }

    @Test
    void newestPointWins() {
        assertThat(rule.findNewest(at(0, 0), null, List.of(at(10, 0.0001), at(20, 0.0002))))
                .contains(at(20, 0.0002));
    }

    @Test
    void latePointDoesNotMoveVehicle() {
        assertThat(rule.findNewest(at(20, 0), null, List.of(at(10, 0.0001)))).isEmpty();
    }

    @Test
    void singleJumpIsIgnored() {
        assertThat(rule.findNewest(at(0, 0), null, List.of(at(10, FAR)))).isEmpty();
        assertThat(rule.findNewest(at(0, 0), null, List.of(at(10, FAR), at(20, 0.0001))))
                .contains(at(20, 0.0001));
    }

    @Test
    void twoPointsInNewPlaceMoveVehicle() {
        assertThat(rule.findNewest(at(0, 0), null, List.of(at(10, FAR), at(20, FAR)))).contains(at(20, FAR));
    }

    @Test
    void secondPointInNewPlaceMayComeInNextBatch() {
        assertThat(rule.findNewest(at(0, 0), at(10, FAR), List.of(at(20, FAR)))).contains(at(20, FAR));
    }

    @Test
    void noiseWithinSecondIsNotJump() {
        Point close = new Point(START.plusMillis(1), 42.95 + 0.0002, 74.3, 0.0, null);

        assertThat(rule.findNewest(at(0, 0), null, List.of(close))).contains(close);
    }

    @Test
    void missingSpeedIsCalculated() {
        // 0.001 градуса широты это 111 м. За 40 секунд получается 10 км/ч.
        Point withoutSpeed = new Point(START.plusSeconds(40), 42.951, 74.3, null, null);

        Point newest = rule.findNewest(at(0, 0), null, List.of(withoutSpeed)).orElseThrow();

        assertThat(newest.speedKmh()).isCloseTo(10, within(0.1));
    }

    private static Point at(int seconds, double latShift) {
        return new Point(START.plusSeconds(seconds), 42.95 + latShift, 74.3, 10.0, null);
    }
}
