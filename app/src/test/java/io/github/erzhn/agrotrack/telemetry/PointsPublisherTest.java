package io.github.erzhn.agrotrack.telemetry;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

/** Очередь здесь ненастоящая: так можно показать отказы, которые вживую почти не поймать. */
class PointsPublisherTest {

    private static final PointsMessage MESSAGE = new PointsMessage(1, 1, Instant.EPOCH, List.of());

    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final PointsPublisher publisher = new PointsPublisher(rabbit,
            new TelemetryProperties(Duration.ZERO, Duration.ZERO, 0, 0, Duration.ofMillis(100)));

    @Test
    void confirmedMessageIsPublished() {
        whenSent(correlation -> correlation.getFuture().complete(new CorrelationData.Confirm(true, null)));

        assertThatCode(() -> publisher.publish(MESSAGE)).doesNotThrowAnyException();
    }

    @Test
    void refusalIsError() {
        whenSent(correlation -> correlation.getFuture().complete(new CorrelationData.Confirm(false, "нет места")));

        assertPublishFails();
    }

    @Test
    void silenceIsError() {
        whenSent(correlation -> { });

        assertPublishFails();
    }

    @Test
    void missingQueueIsError() {
        whenSent(correlation -> {
            correlation.setReturned(new ReturnedMessage(new Message(new byte[0]), 312, "NO_ROUTE", "", "x"));
            correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
        });

        assertPublishFails();
    }

    @Test
    void lostConnectionIsError() {
        doThrow(new AmqpConnectException(new RuntimeException("нет связи")))
                .when(rabbit).convertAndSend(eq(""), any(String.class), any(Object.class), any(CorrelationData.class));

        assertPublishFails();
    }

    private void assertPublishFails() {
        assertThatThrownBy(() -> publisher.publish(MESSAGE)).isInstanceOf(QueueUnavailableException.class);
    }

    private void whenSent(Consumer<CorrelationData> answer) {
        doAnswer(call -> {
            answer.accept(call.getArgument(3));
            return null;
        }).when(rabbit).convertAndSend(eq(""), any(String.class), any(Object.class), any(CorrelationData.class));
    }
}
