package io.github.erzhn.agrotrack.telemetry;

import java.time.Instant;
import java.util.List;

/** Сообщение в очереди: проверенные точки одного трекера. */
record PointsMessage(long trackerId, long vehicleId, Instant receivedAt, List<Point> points) {
}
