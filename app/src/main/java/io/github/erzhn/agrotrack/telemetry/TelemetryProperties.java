package io.github.erzhn.agrotrack.telemetry;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Правила приёма координат. Значения лежат в application.yaml.
 *
 * @param maxFuture      насколько часы трекера могут спешить
 * @param maxAge         точки старше не принимаем
 * @param maxSpeedKmh    наибольшая скорость, которую может прислать трекер
 * @param jumpSpeedKmh   если между точками пришлось бы ехать быстрее, это скачок GPS
 * @param confirmTimeout сколько ждём подтверждения от очереди
 */
@ConfigurationProperties("agrotrack.telemetry")
record TelemetryProperties(Duration maxFuture, Duration maxAge, double maxSpeedKmh, double jumpSpeedKmh,
        Duration confirmTimeout) {
}
