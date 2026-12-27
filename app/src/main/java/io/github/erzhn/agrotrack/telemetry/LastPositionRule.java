package io.github.erzhn.agrotrack.telemetry;

import java.util.List;
import java.util.Optional;

/**
 * Решает, куда передвинуть машину на карте. Без базы и Spring, поэтому легко проверить тестами.
 * <ul>
 * <li>Опоздавшая точка машину не двигает.</li>
 * <li>Одиночный скачок GPS тоже.</li>
 * <li>Но если вслед за «скачком» пришла точка рядом с ним, машина и правда там:
 * иначе одна неверная первая точка навсегда оставила бы машину не на своём месте.</li>
 * </ul>
 */
class LastPositionRule {

    /** Ближе этого GPS просто дрожит, и расчёт скорости за доли секунды ничего не значит. */
    private static final double NOISE_METERS = 50;

    private final double jumpSpeedKmh;

    LastPositionRule(double jumpSpeedKmh) {
        this.jumpSpeedKmh = jumpSpeedKmh;
    }

    /**
     * @param current  положение сейчас или {@code null}, если данных ещё не было
     * @param previous последняя точка новее текущего положения, уже лежащая в базе, или {@code null}
     * @param fresh    новые точки по возрастанию времени
     * @return новое положение; пусто, если машина остаётся на месте
     */
    Optional<Point> findNewest(Point current, Point previous, List<Point> fresh) {
        Point position = current;
        Point suspicious = previous;
        for (Point point : fresh) {
            if (position != null && !point.recordedAt().isAfter(position.recordedAt())) {
                continue;
            }
            if (position == null || isReachable(position, point)
                    || suspicious != null && isReachable(suspicious, point)) {
                position = withSpeed(position, point);
                suspicious = null;
            } else {
                suspicious = point;
            }
        }
        return position == current ? Optional.empty() : Optional.of(position);
    }

    private boolean isReachable(Point from, Point to) {
        return from.distanceMetersTo(to) <= NOISE_METERS || from.speedKmhTo(to) <= jumpSpeedKmh;
    }

    /** Если трекер не прислал скорость, считаем её сами по двум соседним точкам. */
    private Point withSpeed(Point previous, Point point) {
        if (point.speedKmh() != null || previous == null || !isReachable(previous, point)) {
            return point;
        }
        return point.withSpeed(previous.speedKmhTo(point));
    }
}
