package io.github.erzhn.agrotrack.simulator;

import java.util.concurrent.atomic.LongAdder;

/** Общие счётчики всех машин. LongAdder можно увеличивать из многих потоков сразу. */
final class Totals {

    final LongAdder stored = new LongAdder();
    final LongAdder broken = new LongAdder();
    final LongAdder requests = new LongAdder();
    final LongAdder failures = new LongAdder();
    final LongAdder duplicates = new LongAdder();
    final LongAdder late = new LongAdder();
    final LongAdder lost = new LongAdder();

    @Override
    public String toString() {
        return "запросов %d, из них неудачных %d; повторно отправлено точек %d, опоздавших %d, ошибочных %d"
                .formatted(requests.sum(), failures.sum(), duplicates.sum(), late.sum(), broken.sum());
    }
}
