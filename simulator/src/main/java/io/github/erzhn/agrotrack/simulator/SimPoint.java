package io.github.erzhn.agrotrack.simulator;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** @param valid примет ли точку сервер: только такие считаем в итоге */
record SimPoint(Instant recordedAt, double lat, double lon, double speedKmh, double heading, boolean valid) {

    /** JSON собран вручную: здесь только числа и время, а отдельная библиотека утяжелила бы программу. */
    static String toJson(List<SimPoint> points) {
        return points.stream().map(SimPoint::toJson).collect(Collectors.joining(",", "{\"points\":[", "]}"));
    }

    private String toJson() {
        // Locale.ROOT: в русской настройке дробная часть отделяется запятой, и JSON сломался бы.
        return String.format(Locale.ROOT,
                "{\"recordedAt\":\"%s\",\"lat\":%.6f,\"lon\":%.6f,\"speedKmh\":%.1f,\"heading\":%.0f}",
                recordedAt, lat, lon, speedKmh, heading);
    }
}
