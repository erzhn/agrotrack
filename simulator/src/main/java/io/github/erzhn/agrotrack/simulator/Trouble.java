package io.github.erzhn.agrotrack.simulator;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/** Неприятности, которые бывают у настоящих трекеров. Все случайности идут из одного Random. */
final class Trouble {

    private static final double OUTAGE_CHANCE = 0.01;
    private static final double DUPLICATE_CHANCE = 0.05;
    private static final double LATE_CHANCE = 0.03;
    private static final double BROKEN_CHANCE = 0.02;

    private final Random random;
    private final List<SimPoint> late = new ArrayList<>();
    private int silentTicks;

    Trouble(Random random) {
        this.random = random;
    }

    /** Пропала связь: от 5 до 25 отправок подряд не получатся, точки копятся в трекере. */
    boolean isOffline() {
        if (silentTicks > 0) {
            silentTicks--;
            return true;
        }
        if (random.nextDouble() < OUTAGE_CHANCE) {
            silentTicks = random.nextInt(5, 26);
        }
        return silentTicks > 0;
    }

    /** Трекер не заметил ответа и прислал ту же пачку ещё раз. */
    boolean sendsTwice() {
        return random.nextDouble() < DUPLICATE_CHANCE;
    }

    /** Точка задержалась и придёт позже своих соседей. */
    boolean delays(SimPoint point) {
        if (random.nextDouble() < LATE_CHANCE) {
            late.add(point);
            return true;
        }
        return false;
    }

    /** Задержавшиеся точки: примерно через десять отправок либо сразу, если пора заканчивать. */
    List<SimPoint> takeLate(boolean now) {
        if (late.isEmpty() || !now && random.nextDouble() > 0.1) {
            return List.of();
        }
        List<SimPoint> result = List.copyOf(late);
        late.clear();
        return result;
    }

    /**
     * Лишняя точка с неверными координатами через полсекунды после настоящей.
     * Первые три вида сервер отклонит. Скачок на 100 км выглядит обычной точкой, его сервер сохранит.
     */
    Optional<SimPoint> brokenAfter(SimPoint point) {
        if (random.nextDouble() >= BROKEN_CHANCE) {
            return Optional.empty();
        }
        var time = point.recordedAt().plusMillis(500);
        return Optional.of(switch (random.nextInt(4)) {
            case 0 -> new SimPoint(time, 0, 0, 0, 0, false);
            case 1 -> new SimPoint(time, 95, point.lon(), point.speedKmh(), point.heading(), false);
            case 2 -> new SimPoint(time, point.lat(), point.lon(), 900, point.heading(), false);
            default -> new SimPoint(time, point.lat() + 0.9, point.lon(), point.speedKmh(), point.heading(), true);
        });
    }
}
