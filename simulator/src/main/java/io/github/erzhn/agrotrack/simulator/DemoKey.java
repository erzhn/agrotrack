package io.github.erzhn.agrotrack.simulator;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Ключ демо-трекера из общего секрета. Правило должно совпадать с DemoKeys в приложении. */
final class DemoKey {

    private DemoKey() {
    }

    static String of(String seed, int number) {
        byte[] id = Arrays.copyOf(hmac(seed, "id-" + number), 8);
        byte[] secret = hmac(seed, "secret-" + number);
        return "agt_" + HexFormat.of().formatHex(id) + "_"
                + Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
    }

    private static byte[] hmac(String seed, String text) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(seed.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(text.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("В Java нет HmacSHA256", e);
        }
    }
}
