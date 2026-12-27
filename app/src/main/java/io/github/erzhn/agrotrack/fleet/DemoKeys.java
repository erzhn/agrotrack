package io.github.erzhn.agrotrack.fleet;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Ключи демо-трекеров из общего секрета. Симулятор считает их так же,
 * поэтому копировать 25 ключей руками не нужно. Правило должно совпадать с DemoKey в модуле simulator.
 */
final class DemoKeys {

    private final String seed;

    DemoKeys(String seed) {
        this.seed = seed;
    }

    TrackerKey key(int number) {
        byte[] id = Arrays.copyOf(hmac("id-" + number), 8);
        byte[] secret = hmac("secret-" + number);
        return new TrackerKey(HexFormat.of().formatHex(id),
                Base64.getUrlEncoder().withoutPadding().encodeToString(secret));
    }

    private byte[] hmac(String text) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(seed.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(text.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("В Java нет HmacSHA256", e);
        }
    }
}
