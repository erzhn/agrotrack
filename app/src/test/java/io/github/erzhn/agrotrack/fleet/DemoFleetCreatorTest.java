package io.github.erzhn.agrotrack.fleet;

import io.github.erzhn.agrotrack.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@IntegrationTest
@Transactional
class DemoFleetCreatorTest {

    private static final String SEED = "known-seed-for-tests";

    @Autowired
    private VehicleRepository vehicles;

    @Autowired
    private TrackerRepository trackers;

    @Autowired
    private TrackerAuthenticator authenticator;

    /** Та же строка проверяется в модуле simulator: если правила разойдутся, упадёт один из тестов. */
    @Test
    void keyIsTheSameAsInSimulator() {
        assertThat(new DemoKeys(SEED).key(1).value())
                .isEqualTo("agt_9db81be21de78ce0_eWpQA9f59Wkgsegfb6-XBWnNCWwwL3IoaxMw0BoeB74");
    }

    @Test
    void createsFleetOnce() {
        start(SEED);
        start(SEED);

        assertThat(trackers.findAll()).hasSize(25).allMatch(tracker -> tracker.getVehicle() != null);
        assertThat(vehicles.count()).isEqualTo(25);
        assertThat(authenticate(SEED, 25)).isTrue();
    }

    @Test
    void newSeedReplacesKeys() {
        start(SEED);
        start("another-seed-for-tests");

        assertThat(authenticate(SEED, 1)).isFalse();
        assertThat(authenticate("another-seed-for-tests", 1)).isTrue();
        assertThat(vehicles.count()).isEqualTo(25);
    }

    @Test
    void withoutSeedNothingIsCreated() {
        start("");

        assertThat(vehicles.count()).isZero();
        assertThatThrownBy(() -> start("short")).hasMessageContaining("DEMO_KEY_SEED");
    }

    private void start(String seed) {
        new DemoFleetCreator(seed, vehicles, trackers).run(new DefaultApplicationArguments());
        trackers.flush();
    }

    private boolean authenticate(String seed, int number) {
        return authenticator.authenticate(new DemoKeys(seed).key(number).value()).isPresent();
    }
}
