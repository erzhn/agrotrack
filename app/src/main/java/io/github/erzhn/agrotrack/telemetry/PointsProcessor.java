package io.github.erzhn.agrotrack.telemetry;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Сохраняет точки и обновляет последнее положение машины. */
@Service
class PointsProcessor {

    private final PointRepository points;
    private final VehicleStateRepository states;
    private final LastPositionRule rule;

    PointsProcessor(PointRepository points, VehicleStateRepository states, TelemetryProperties properties) {
        this.points = points;
        this.states = states;
        this.rule = new LastPositionRule(properties.jumpSpeedKmh());
    }

    /** Одна транзакция: либо сохранится всё, либо ничего, и тогда сообщение обработают заново. */
    @Transactional
    public void process(PointsMessage message) {
        Set<Instant> inserted = points.insertNew(message);
        // Повторы дальше не идут: их уже обработали в прошлый раз.
        List<Point> fresh = message.points().stream()
                .filter(point -> inserted.remove(point.recordedAt()))
                .sorted(Comparator.comparing(Point::recordedAt))
                .toList();

        Optional<Point> current = states.findForUpdate(message.vehicleId());
        Optional<Point> newest = findNewest(message.trackerId(), current, fresh);
        if (newest.isPresent()) {
            states.save(message.vehicleId(), newest.get(), message.receivedAt());
        } else {
            states.touch(message.vehicleId(), message.receivedAt());
        }
    }

    private Optional<Point> findNewest(long trackerId, Optional<Point> current, List<Point> fresh) {
        if (fresh.isEmpty()) {
            return Optional.empty();
        }
        // Точка между текущим положением и новыми: возможно, прошлая пачка кончилась скачком.
        Optional<Point> previous = current.flatMap(point ->
                points.findLastBetween(trackerId, point.recordedAt(), fresh.getFirst().recordedAt()));
        return rule.findNewest(current.orElse(null), previous.orElse(null), fresh);
    }
}
