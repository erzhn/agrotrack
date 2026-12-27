package io.github.erzhn.agrotrack.telemetry;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/** Пачка точек от трекера. */
record TelemetryRequest(
        @NotEmpty(message = "Пачка пуста")
        @Size(max = 500, message = "В пачке не больше 500 точек")
        List<PointRequest> points) {

    /**
     * Поля могут отсутствовать, поэтому здесь Double, а не double.
     * Каждую точку проверяет {@link PointValidator}: одна плохая не должна губить всю пачку.
     */
    record PointRequest(Instant recordedAt, Double lat, Double lon, Double speedKmh, Double heading) {
    }
}
