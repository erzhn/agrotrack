package io.github.erzhn.agrotrack.telemetry;

import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * Точки пишем через JDBC, а не через JPA: вся пачка уходит одной командой,
 * и база сразу отвечает, какие строки действительно новые.
 */
@Repository
class PointRepository {

    static final RowMapper<Point> POINT = (row, number) -> new Point(
            row.getObject("recorded_at", OffsetDateTime.class).toInstant(),
            row.getDouble("lat"), row.getDouble("lon"),
            row.getObject("speed_kmh", Double.class), row.getObject("heading", Double.class));

    private final JdbcTemplate jdbc;

    PointRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Сохраняет новые точки, повторы молча пропускает. Возвращает время тех, что записаны сейчас. */
    Set<Instant> insertNew(PointsMessage message) {
        List<Point> points = message.points();
        List<Instant> inserted = jdbc.query("""
                insert into position_points
                    (tracker_id, vehicle_id, received_at, recorded_at, location, speed_kmh, heading)
                select ?::bigint, ?::bigint, ?::timestamptz, p.recorded_at,
                       ST_SetSRID(ST_MakePoint(p.lon, p.lat), 4326), p.speed_kmh, p.heading
                from unnest(?::timestamptz[], ?::float8[], ?::float8[], ?::float8[], ?::float8[])
                    as p (recorded_at, lat, lon, speed_kmh, heading)
                on conflict (tracker_id, recorded_at) do nothing
                returning recorded_at
                """,
                statement -> {
                    statement.setLong(1, message.trackerId());
                    statement.setLong(2, message.vehicleId());
                    statement.setObject(3, toDatabase(message.receivedAt()));
                    statement.setArray(4, array(statement, "timestamptz", points,
                            point -> point.recordedAt().toString()));
                    statement.setArray(5, array(statement, "float8", points, Point::lat));
                    statement.setArray(6, array(statement, "float8", points, Point::lon));
                    statement.setArray(7, array(statement, "float8", points, Point::speedKmh));
                    statement.setArray(8, array(statement, "float8", points, Point::heading));
                },
                (row, number) -> row.getObject(1, OffsetDateTime.class).toInstant());
        return new HashSet<>(inserted);
    }

    /** Последняя точка трекера строго между двумя моментами. */
    Optional<Point> findLastBetween(long trackerId, Instant after, Instant before) {
        return jdbc.query("""
                select recorded_at, ST_Y(location) as lat, ST_X(location) as lon, speed_kmh, heading
                from position_points
                where tracker_id = ? and recorded_at > ? and recorded_at < ?
                order by recorded_at desc
                limit 1
                """, POINT, trackerId, toDatabase(after), toDatabase(before)).stream().findFirst();
    }

    static OffsetDateTime toDatabase(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }

    private static Array array(PreparedStatement statement, String type, List<Point> points,
            Function<Point, Object> field) throws SQLException {
        return statement.getConnection().createArrayOf(type, points.stream().map(field).toArray());
    }
}
