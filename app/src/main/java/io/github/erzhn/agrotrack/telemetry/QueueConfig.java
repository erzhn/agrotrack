package io.github.erzhn.agrotrack.telemetry;

import java.time.Clock;
import java.util.List;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.rabbitmq.autoconfigure.RabbitListenerRetrySettingsCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

/** Очередь точек и очередь для сообщений, которые не удалось обработать. */
@Configuration
class QueueConfig {

    static final String POINTS = "telemetry.points";
    static final String DEAD_LETTERS = "telemetry.points.dlq";

    /** durable: очередь и сообщения переживут перезапуск RabbitMQ. */
    @Bean
    Queue pointsQueue() {
        return QueueBuilder.durable(POINTS)
                // Отклонённое сообщение RabbitMQ сам переложит в dead-letter queue.
                .deadLetterExchange("")
                .deadLetterRoutingKey(DEAD_LETTERS)
                .build();
    }

    @Bean
    Queue deadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTERS).build();
    }

    @Bean
    MessageConverter messageConverter(JsonMapper jsonMapper) {
        return new JacksonJsonMessageConverter(jsonMapper);
    }

    /** Сообщение, которое нельзя прочитать, не станет понятнее со второй попытки: сразу в dead-letter queue. */
    @Bean
    RabbitListenerRetrySettingsCustomizer skipRetryForUnreadableMessages() {
        return settings -> settings.setExceptionExcludes(List.of(MessageConversionException.class));
    }

    /** Часы отдельным объектом: в тестах их можно остановить. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
