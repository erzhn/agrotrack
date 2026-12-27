package io.github.erzhn.agrotrack.simulator;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class SimulatorTest {

    private static final Instant START = Instant.parse("2026-12-25T08:00:00Z");

    /** Та же строка проверяется в приложении, в DemoFleetCreatorTest. */
    @Test
    void keyIsTheSameAsInApplication() {
        assertThat(DemoKey.of("known-seed-for-tests", 1))
                .isEqualTo("agt_9db81be21de78ce0_eWpQA9f59Wkgsegfb6-XBWnNCWwwL3IoaxMw0BoeB74");
    }

    @Test
    void jsonUsesDotEvenInRussianLocale() {
        Locale before = Locale.getDefault();
        Locale.setDefault(Locale.of("ru"));
        try {
            assertThat(SimPoint.toJson(List.of(new SimPoint(START, 42.95, 74.3, 8.4, 90, true)))).isEqualTo(
                    "{\"points\":[{\"recordedAt\":\"2026-12-25T08:00:00Z\",\"lat\":42.950000,\"lon\":74.300000,"
                            + "\"speedKmh\":8.4,\"heading\":90}]}");
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void routeIsClosedAndHasDirection() {
        Route route = Route.road(42.94, 74.28, 1000, 500);

        assertThat(route.lengthMeters()).isCloseTo(3000, within(1.0));
        assertThat(route.at(500).heading()).isCloseTo(90, within(0.1));
        assertThat(route.at(1200).heading()).isCloseTo(0, within(0.1));
        assertThat(route.at(route.lengthMeters() + 500).lon()).isCloseTo(route.at(500).lon(), within(1e-9));
    }

    @Test
    void sameSeedGivesSameMovement() {
        Machine first = Machine.demo(1, new Random(7));
        Machine second = Machine.demo(1, new Random(7));

        for (int i = 0; i < 100; i++) {
            Instant time = START.plusSeconds(i * 5L);
            assertThat(first.move(Duration.ofSeconds(5), time)).isEqualTo(second.move(Duration.ofSeconds(5), time));
        }
    }

    @Test
    void answerDecidesWhetherToRepeat() {
        assertThat(TelemetryClient.resultOf(202)).isEqualTo(TelemetryClient.Result.ACCEPTED);
        assertThat(TelemetryClient.resultOf(401)).isEqualTo(TelemetryClient.Result.REFUSED);
        assertThat(TelemetryClient.resultOf(403)).isEqualTo(TelemetryClient.Result.RETRY);
        assertThat(TelemetryClient.resultOf(503)).isEqualTo(TelemetryClient.Result.RETRY);
    }

    @Test
    void settingsAreChecked() {
        assertThat(Settings.from(Map.of("DEMO_KEY_SEED", "seed")).vehicles()).isEqualTo(25);
        assertThatThrownBy(() -> Settings.from(Map.of())).hasMessageContaining("DEMO_KEY_SEED");
        assertThatThrownBy(() -> Settings.from(Map.of("DEMO_KEY_SEED", "seed", "SIM_VEHICLES", "26")))
                .hasMessageContaining("SIM_VEHICLES");
    }
}
