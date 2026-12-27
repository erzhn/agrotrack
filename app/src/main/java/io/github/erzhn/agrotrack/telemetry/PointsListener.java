package io.github.erzhn.agrotrack.telemetry;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Берёт сообщения из очереди по одному, чтобы точки машины шли по порядку.
 * Если обработка упала, Spring повторит её через 1, 2 и 4 секунды, потом сообщение уйдёт в dead-letter queue.
 */
@Component
class PointsListener {

    private final PointsProcessor processor;

    PointsListener(PointsProcessor processor) {
        this.processor = processor;
    }

    @RabbitListener(queues = QueueConfig.POINTS)
    void onMessage(PointsMessage message) {
        processor.process(message);
    }
}
