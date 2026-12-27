package io.github.erzhn.agrotrack.simulator;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

/** Отправляет точки так же, как настоящий трекер: по HTTP, с ключом в заголовке. */
final class TelemetryClient {

    enum Result {
        /** Сервер сохранил, точки можно забыть. */
        ACCEPTED,
        /** Сервер или связь подвели, точки нужно прислать ещё раз. */
        RETRY,
        /** Повторять бесполезно: неверный ключ или запрос. */
        REFUSED
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final URI uri;

    TelemetryClient(URI target) {
        this.uri = target.resolve("/api/v1/telemetry");
    }

    Result send(String key, List<SimPoint> points) throws InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("X-Tracker-Key", key)
                .POST(HttpRequest.BodyPublishers.ofString(SimPoint.toJson(points)))
                .build();
        try {
            return resultOf(http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode());
        } catch (IOException e) {
            return Result.RETRY;
        }
    }

    static Result resultOf(int status) {
        return switch (status) {
            case 202 -> Result.ACCEPTED;
            case 400, 401 -> Result.REFUSED;
            // 403 тоже повторяем: администратор может включить трекер обратно.
            default -> Result.RETRY;
        };
    }
}
