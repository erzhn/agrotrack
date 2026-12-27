package io.github.erzhn.agrotrack.fleet;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Ключ трекера вида {@code agt_номер_секрет}.
 * По номеру находим трекер в базе, а секрет сравниваем с хешем.
 */
record TrackerKey(String id, String secret) {

    private static final String PREFIX = "agt";
    private static final SecureRandom RANDOM = new SecureRandom();

    static TrackerKey generate() {
        byte[] id = new byte[8];
        byte[] secret = new byte[32];
        RANDOM.nextBytes(id);
        RANDOM.nextBytes(secret);
        return new TrackerKey(HexFormat.of().formatHex(id),
                Base64.getUrlEncoder().withoutPadding().encodeToString(secret));
    }

    /** Разбирает строку из запроса. Пустой результат: это вообще не похоже на наш ключ. */
    static Optional<TrackerKey> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        // Не больше трёх частей: в самом секрете тоже может встретиться «_».
        String[] parts = text.split("_", 3);
        if (parts.length != 3 || !PREFIX.equals(parts[0]) || parts[1].isEmpty() || parts[2].isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new TrackerKey(parts[1], parts[2]));
    }

    /**
     * SHA-256, а не BCrypt: секрет это 32 случайных байта, перебрать его нельзя,
     * а проверка идёт на каждую пачку точек и должна быть быстрой.
     */
    String hash() {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("В Java нет SHA-256", e);
        }
    }

    /** Сравнение за одинаковое время: по скорости ответа нельзя угадать начало хеша. */
    boolean matches(String expectedHash) {
        return MessageDigest.isEqual(hash().getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8));
    }

    /** Полный ключ. Показываем его администратору один раз. */
    String value() {
        return PREFIX + "_" + id + "_" + secret;
    }

    /** Чтобы секрет случайно не попал в журнал. */
    @Override
    public String toString() {
        return "TrackerKey[id=" + id + "]";
    }
}
