package io.github.erzhn.agrotrack.fleet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class TrackerKeyTest {

    @Test
    void issuedKeyIsReadBackUnchanged() {
        // Много раз, потому что в случайном секрете бывает и «_», и «-».
        for (int i = 0; i < 1000; i++) {
            TrackerKey key = TrackerKey.generate();
            assertThat(TrackerKey.parse(key.value())).contains(key);
        }
    }

    @Test
    void hashIsSha256() {
        // Известный пример SHA-256 для строки «abc».
        assertThat(new TrackerKey("id", "abc").hash())
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void anotherSecretDoesNotMatch() {
        String hash = new TrackerKey("id", "secret").hash();

        assertThat(new TrackerKey("id", "secret").matches(hash)).isTrue();
        assertThat(new TrackerKey("id", "Secret").matches(hash)).isFalse();
    }

    @Test
    void secretIsHiddenInLogs() {
        assertThat(new TrackerKey("id", "very-secret").toString()).doesNotContain("very-secret");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"hello", "agt_", "agt_id", "agt_id_", "agt__secret", "xyz_id_secret"})
    void garbageIsNotAKey(String text) {
        assertThat(TrackerKey.parse(text)).isEmpty();
    }
}
