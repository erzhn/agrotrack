package io.github.erzhn.agrotrack.fleet;

import java.time.Instant;

/** Когда от машины пришли данные и с какой скоростью она ехала. Скорость может быть неизвестна. */
public record VehicleActivity(Instant lastReceivedAt, Double speedKmh) {
}
