package io.github.erzhn.agrotrack.telemetry;

/** Очередь не подтвердила, что сохранила точки. Трекер должен прислать их ещё раз. */
class QueueUnavailableException extends RuntimeException {

    QueueUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
