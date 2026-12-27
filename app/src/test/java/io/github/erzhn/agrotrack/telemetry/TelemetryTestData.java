package io.github.erzhn.agrotrack.telemetry;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.JdbcTemplate;

/** Запросы для тестов и короткие вопросы к базе. */
class TelemetryTestData {

    static final Instant TODAY = Instant.now().truncatedTo(ChronoUnit.HOURS).minus(1, ChronoUnit.HOURS);

    private final JdbcTemplate jdbc;

    TelemetryTestData(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void clean() {
        jdbc.execute("truncate position_points, vehicle_state, trackers, vehicles restart identity");
    }

    int countPoints() {
        return jdbc.queryForObject("select count(*) from position_points", Integer.class);
    }

    Instant lastPositionTime(long vehicleId) {
        return jdbc.queryForObject("select recorded_at from vehicle_state where vehicle_id = ?",
                (row, number) -> row.getTimestamp(1).toInstant(), vehicleId);
    }

    static String batch(String... points) {
        return Arrays.stream(points).collect(Collectors.joining(",", "{\"points\":[", "]}"));
    }

    static String point(Instant time, double lat, double lon) {
        return String.format(Locale.ROOT, "{\"recordedAt\":\"%s\",\"lat\":%f,\"lon\":%f,\"speedKmh\":10}", time, lat, lon);
    }
}
