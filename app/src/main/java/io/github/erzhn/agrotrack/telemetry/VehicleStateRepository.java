package io.github.erzhn.agrotrack.telemetry;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import io.github.erzhn.agrotrack.fleet.VehicleActivity;
import io.github.erzhn.agrotrack.fleet.VehicleActivitySource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import static io.github.erzhn.agrotrack.telemetry.PointRepository.toDatabase;

/** Последнее положение каждой машины. */
@Repository
class VehicleStateRepository implements VehicleActivitySource {

    private final JdbcTemplate jdbc;

    VehicleStateRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Строка остаётся занятой до конца транзакции: второй обработчик подождёт и увидит свежее положение. */
    Optional<Point> findForUpdate(long vehicleId) {
        return jdbc.query("""
                select recorded_at, ST_Y(location) as lat, ST_X(location) as lon, speed_kmh, heading
                from vehicle_state
                where vehicle_id = ?
                for update
                """, PointRepository.POINT, vehicleId).stream().findFirst();
    }

    /** Условие в конце страхует: даже при ошибке в коде старая точка не затрёт новую. */
    void save(long vehicleId, Point point, Instant receivedAt) {
        jdbc.update("""
                insert into vehicle_state (vehicle_id, recorded_at, received_at, location, speed_kmh, heading)
                values (?, ?, ?, ST_SetSRID(ST_MakePoint(?, ?), 4326), ?, ?)
                on conflict (vehicle_id) do update
                set recorded_at = excluded.recorded_at,
                    received_at = greatest(vehicle_state.received_at, excluded.received_at),
                    location    = excluded.location,
                    speed_kmh   = excluded.speed_kmh,
                    heading     = excluded.heading
                where excluded.recorded_at > vehicle_state.recorded_at
                """,
                vehicleId, toDatabase(point.recordedAt()), toDatabase(receivedAt), point.lon(), point.lat(),
                point.speedKmh(), point.heading());
    }

    /** Машина на связи, но положение прежнее: пришли повторы, опоздавшие точки или скачок. */
    void touch(long vehicleId, Instant receivedAt) {
        jdbc.update("update vehicle_state set received_at = greatest(received_at, ?) where vehicle_id = ?",
                toDatabase(receivedAt), vehicleId);
    }

    @Override
    public Map<Long, VehicleActivity> findAll() {
        Map<Long, VehicleActivity> result = new HashMap<>();
        jdbc.query("select vehicle_id, received_at, speed_kmh from vehicle_state", row -> {
            result.put(row.getLong("vehicle_id"), new VehicleActivity(
                    row.getObject("received_at", OffsetDateTime.class).toInstant(),
                    row.getObject("speed_kmh", Double.class)));
        });
        return result;
    }
}
