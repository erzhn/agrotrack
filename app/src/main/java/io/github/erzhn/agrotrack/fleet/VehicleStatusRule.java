package io.github.erzhn.agrotrack.fleet;

import java.time.Clock;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Определяет статус машины. В базе он не хранится: «Нет связи» наступает само, без новых данных. */
@Component
class VehicleStatusRule {

    /**
     * @param noDataAfter   столько тишины считаем потерей связи
     * @param movingFromKmh медленнее этого машина стоит, а GPS просто дрожит
     */
    @ConfigurationProperties("agrotrack.status")
    record Properties(Duration noDataAfter, double movingFromKmh) {
    }

    private final Properties properties;
    private final Clock clock;

    VehicleStatusRule(Properties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    /** @param activity {@code null}, если данных ещё не было */
    VehicleStatus of(boolean archived, VehicleActivity activity) {
        if (archived) {
            return VehicleStatus.ARCHIVED;
        }
        if (activity == null) {
            return VehicleStatus.WAITING_FOR_DATA;
        }
        if (activity.lastReceivedAt().isBefore(clock.instant().minus(properties.noDataAfter()))) {
            return VehicleStatus.NO_CONNECTION;
        }
        boolean moving = activity.speedKmh() != null && activity.speedKmh() >= properties.movingFromKmh();
        return moving ? VehicleStatus.MOVING : VehicleStatus.STOPPED;
    }
}
