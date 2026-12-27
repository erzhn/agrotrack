package io.github.erzhn.agrotrack.telemetry;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/** Кладёт точки в очередь и ждёт подтверждения. */
@Component
class PointsPublisher {

    private final RabbitTemplate rabbit;
    private final TelemetryProperties properties;

    PointsPublisher(RabbitTemplate rabbit, TelemetryProperties properties) {
        this.rabbit = rabbit;
        this.properties = properties;
    }

    /**
     * Возвращается, только когда RabbitMQ подтвердил, что сохранил сообщение.
     * Без этого трекер получил бы 202 и удалил точки, которых у нас нет.
     */
    void publish(PointsMessage message) {
        CorrelationData correlation = new CorrelationData();
        try {
            // Пустой обменник: сообщение идёт прямо в очередь с этим именем.
            rabbit.convertAndSend("", QueueConfig.POINTS, message, correlation);
            CorrelationData.Confirm confirm = correlation.getFuture()
                    .get(properties.confirmTimeout().toMillis(), TimeUnit.MILLISECONDS);
            if (!confirm.ack()) {
                throw new QueueUnavailableException("Очередь отказалась принять точки", null);
            }
            if (correlation.getReturned() != null) {
                // Подтверждение приходит и тогда, когда такой очереди нет: сообщение при этом возвращается.
                throw new QueueUnavailableException("Очередь для точек не найдена", null);
            }
        } catch (AmqpException | ExecutionException | TimeoutException e) {
            throw new QueueUnavailableException("Очередь не ответила", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new QueueUnavailableException("Ожидание очереди прервано", e);
        }
    }
}
