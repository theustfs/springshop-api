package online.springshop.api.modules.messaging.infrastructure.event.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import online.springshop.api.modules.messaging.application.model.OutboxEvent;
import online.springshop.api.modules.messaging.application.model.OutboxEventType;
import online.springshop.api.modules.messaging.infrastructure.event.rabbitmq.constants.RabbitExchanges;
import online.springshop.api.modules.messaging.infrastructure.event.rabbitmq.constants.RabbitRoutingKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Rabbit MQ outbox event publisher unit tests")
class RabbitMQOutboxEventPublisherUnitTest
{
    @Mock
    private RabbitTemplate rabbitTemplate;

    private RabbitMQOutboxEventPublisher publisher;
    private final UUID eventId = UUID.randomUUID();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp () throws Exception
    {
        publisher = new RabbitMQOutboxEventPublisher(rabbitTemplate, objectMapper);
    }

    @Test
    @DisplayName("Should publish when RabbitMQ confirms the event and does not return it")
    void publishesAndAcceptsConfirmedRoutedMessage () throws Exception
    {
        completeWithConfirm(true, null);

        publisher.publish(event());

        verify(rabbitTemplate).convertAndSend(
            eq(RabbitExchanges.ACCOUNT_OPERATION_EXCHANGE),
            eq(RabbitRoutingKeys.ACCOUNT_OPERATION_ROUTING_KEY),
            any(),
            any(MessagePostProcessor.class),
            argThat(correlation -> eventId.toString().equals(correlation.getId()))
        );
    }

    @Test
    @DisplayName("Should reject a negative publisher confirm")
    void rejectsNegativePublisherConfirm ()
    {
        doAnswer(invocation -> {
            CorrelationData correlationData = invocation.getArgument(4);
            correlationData.getFuture().complete(new CorrelationData.Confirm(false, "broker nack"));
            return null;
        }).when(rabbitTemplate).convertAndSend(
            anyString(), anyString(), any(), any(MessagePostProcessor.class), any(CorrelationData.class)
        );

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> publisher.publish(event()));

        assertTrue(error.getMessage().contains("broker nack"));
    }

    @Test
    @DisplayName("Should reject a message returned as unroutable")
    void rejectsReturnedUnroutableMessage ()
    {
        doAnswer(invocation -> {
            CorrelationData correlationData = invocation.getArgument(4);
            correlationData.setReturned(new ReturnedMessage(
                new Message(new byte[0], new MessageProperties()), 312, "NO_ROUTE", "exchange", "key"
            ));
            correlationData.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate).convertAndSend(
            anyString(), anyString(), any(), any(MessagePostProcessor.class), any(CorrelationData.class)
        );

        assertThrows(IllegalStateException.class, () -> publisher.publish(event()));
    }

    @Test
    @DisplayName("Should set the outbox event ID as the message ID")
    void setsEventIdAsMessageId () throws Exception
    {
        doAnswer(invocation -> {
            MessagePostProcessor postProcessor = invocation.getArgument(3);
            var message = postProcessor.postProcessMessage(
                new Message(new byte[0], new MessageProperties())
            );
            assertEquals(eventId.toString(), message.getMessageProperties().getMessageId());
            CorrelationData correlationData = invocation.getArgument(4);
            correlationData.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate).convertAndSend(
            anyString(), anyString(), any(), any(MessagePostProcessor.class), any(CorrelationData.class)
        );

        publisher.publish(event());
    }

    private void completeWithConfirm (boolean ack, String reason)
    {
        doAnswer(invocation -> {
            CorrelationData correlationData = invocation.getArgument(4);
            correlationData.getFuture().complete(new CorrelationData.Confirm(ack, reason));

            return null;
        }).when(rabbitTemplate).convertAndSend(
            anyString(), anyString(), any(), any(MessagePostProcessor.class), any(CorrelationData.class)
        );
    }

    private OutboxEvent event () throws Exception
    {
        return OutboxEvent.builder()
            .id(eventId)
            .type(OutboxEventType.ACCOUNT_OPERATION)
            .version(1)
            .payload(objectMapper.readTree("{\"kind\":\"example\"}"))
            .build();
    }
}
