package io.github.erzhn.agrotrack.simulator;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Один трекер: копит точки и отдаёт их серверу. Точка удаляется, только когда сервер ответил 202. */
final class TrackerDevice {

    /** Сервер принимает не больше 500 точек за раз. */
    private static final int BATCH = 500;

    private final String key;
    private final Machine machine;
    private final Trouble trouble;
    private final TelemetryClient client;
    private final Totals totals;
    private final List<SimPoint> buffer = new ArrayList<>();
    private boolean refused;

    TrackerDevice(String key, Machine machine, Trouble trouble, TelemetryClient client, Totals totals) {
        this.key = key;
        this.machine = machine;
        this.trouble = trouble;
        this.client = client;
        this.totals = totals;
    }

    /** Одна точка и попытка отправить всё накопленное. */
    void tick(Duration interval) throws InterruptedException {
        SimPoint point = machine.move(interval, Instant.now().truncatedTo(ChronoUnit.MILLIS));
        if (trouble.delays(point)) {
            totals.late.increment();
        } else {
            buffer.add(point);
        }
        trouble.brokenAfter(point).ifPresent(buffer::add);
        buffer.addAll(trouble.takeLate(false));
        if (!trouble.isOffline()) {
            sendAll();
        }
    }

    /** Перед выходом отдаёт всё, что осталось. */
    void finish(Duration limit) throws InterruptedException {
        buffer.addAll(trouble.takeLate(true));
        Instant deadline = Instant.now().plus(limit);
        while (!buffer.isEmpty() && !refused && Instant.now().isBefore(deadline)) {
            if (!sendAll()) {
                Thread.sleep(1000);
            }
        }
        totals.lost.add(buffer.stream().filter(SimPoint::valid).count());
    }

    boolean isRefused() {
        return refused;
    }

    private boolean sendAll() throws InterruptedException {
        while (!buffer.isEmpty()) {
            List<SimPoint> batch = List.copyOf(buffer.subList(0, Math.min(BATCH, buffer.size())));
            if (!send(batch)) {
                return false;
            }
            buffer.subList(0, batch.size()).clear();
            long valid = batch.stream().filter(SimPoint::valid).count();
            totals.stored.add(valid);
            totals.broken.add(batch.size() - valid);
            if (trouble.sendsTwice()) {
                totals.duplicates.add(batch.size());
                send(batch);
            }
        }
        return true;
    }

    private boolean send(List<SimPoint> batch) throws InterruptedException {
        TelemetryClient.Result result = client.send(key, batch);
        totals.requests.increment();
        if (result != TelemetryClient.Result.ACCEPTED) {
            totals.failures.increment();
        }
        if (result == TelemetryClient.Result.REFUSED) {
            refused = true;
        }
        return result == TelemetryClient.Result.ACCEPTED;
    }
}
