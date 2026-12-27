package io.github.erzhn.agrotrack.simulator;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Симулятор 25 трекеров. Обычная программа без Spring:
 * с сервером она говорит только по HTTP, как это делали бы настоящие устройства.
 */
public final class SimulatorApplication {

    private static final Duration REPORT_EVERY = Duration.ofSeconds(30);
    private static final Duration FLUSH_LIMIT = Duration.ofSeconds(60);

    private final Settings settings;
    private final Totals totals = new Totals();
    /** Открывается, когда пора заканчивать: вышло время или нажали Ctrl+C. */
    private final CountDownLatch stop = new CountDownLatch(1);
    /** Открывается, когда всё отправлено и итог напечатан. */
    private final CountDownLatch finished = new CountDownLatch(1);

    private SimulatorApplication(Settings settings) {
        this.settings = settings;
    }

    public static void main(String[] args) throws InterruptedException {
        Settings settings;
        try {
            settings = Settings.from(System.getenv());
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(2);
            return;
        }
        boolean ok = new SimulatorApplication(settings).run();
        System.exit(ok ? 0 : 1);
    }

    private boolean run() throws InterruptedException {
        System.out.printf("Машин: %d, точка раз в %d с, сервер: %s%n",
                settings.vehicles(), settings.interval().toSeconds(), settings.target());

        TelemetryClient client = new TelemetryClient(settings.target());
        List<Thread> threads = new ArrayList<>();
        for (int number = 1; number <= settings.vehicles(); number++) {
            int current = number;
            // Виртуальный поток на машину: он почти ничего не стоит, пока ждёт сеть или таймер.
            threads.add(Thread.ofVirtual().name("tracker-" + number).start(() -> drive(current, client)));
        }
        Runtime.getRuntime().addShutdownHook(new Thread(this::stopAndWait));

        waitForStop(threads);
        for (Thread thread : threads) {
            thread.join();
        }
        System.out.println("Итог: " + totals);
        System.out.println("Не доставлено: " + totals.lost.sum());
        // Эту строку читает проверка в CI и сравнивает с числом строк в базе.
        System.out.println("Уникальных точек в базе должно быть: " + totals.stored.sum());
        finished.countDown();
        return totals.lost.sum() == 0;
    }

    private void drive(int number, TelemetryClient client) {
        // У каждой машины свой Random: иначе порядок потоков менял бы результат.
        Random random = new Random(settings.seed() * 1000 + number);
        TrackerDevice device = new TrackerDevice(DemoKey.of(settings.keySeed(), number),
                Machine.demo(number, random), new Trouble(random), client, totals);
        try {
            // Машины начинают не разом, чтобы запросы распределились по всему интервалу.
            boolean stopped = stop.await(settings.interval().toMillis() * number / settings.vehicles(),
                    TimeUnit.MILLISECONDS);
            while (!stopped && !device.isRefused()) {
                Instant next = Instant.now().plus(settings.interval());
                device.tick(settings.interval());
                stopped = stop.await(Math.max(0, Duration.between(Instant.now(), next).toMillis()),
                        TimeUnit.MILLISECONDS);
            }
            device.finish(FLUSH_LIMIT);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (device.isRefused()) {
            System.err.printf("Машина %d: сервер отверг ключ или запрос. Проверьте DEMO_KEY_SEED%n", number);
        }
    }

    private void waitForStop(List<Thread> threads) throws InterruptedException {
        Instant end = settings.duration().isZero() ? Instant.MAX : Instant.now().plus(settings.duration());
        while (Instant.now().isBefore(end) && threads.stream().anyMatch(Thread::isAlive)) {
            Duration left = settings.duration().isZero() ? REPORT_EVERY : Duration.between(Instant.now(), end);
            long wait = Math.min(REPORT_EVERY.toMillis(), Math.max(1, left.toMillis()));
            if (stop.await(wait, TimeUnit.MILLISECONDS)) {
                break;
            }
            System.out.printf("Принято точек: %d; %s%n", totals.stored.sum(), totals);
        }
        stop.countDown();
    }

    /** По Ctrl+C или docker stop даём машинам несколько секунд отправить остаток. */
    private void stopAndWait() {
        stop.countDown();
        try {
            finished.await(8, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
