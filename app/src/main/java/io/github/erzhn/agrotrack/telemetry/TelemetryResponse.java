package io.github.erzhn.agrotrack.telemetry;

import java.util.List;

/** Сколько точек принято в очередь и какие отклонены. */
record TelemetryResponse(int accepted, List<RejectedPoint> rejected) {

    /** @param index место точки в присланной пачке, счёт с нуля */
    record RejectedPoint(int index, RejectReason reason) {
    }
}
