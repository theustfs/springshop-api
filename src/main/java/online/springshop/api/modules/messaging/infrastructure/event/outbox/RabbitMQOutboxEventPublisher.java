package online.springshop.api.modules.messaging.infrastructure.event.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.messaging.application.model.OutboxEvent;
import online.springshop.api.modules.messaging.application.model.OutboxEventType;
import online.springshop.api.modules.messaging.application.port.OutboxEventPublisher;
import online.springshop.api.modules.messaging.infrastructure.event.rabbitmq.constants.RabbitExchanges;
import online.springshop.api.modules.messaging.infrastructure.event.rabbitmq.constants.RabbitRoutingKeys;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@RequiredArgsConstructor
public class RabbitMQOutboxEventPublisher implements OutboxEventPublisher
{
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public void publish (OutboxEvent event) throws JsonProcessingException, ExecutionException, InterruptedException, TimeoutException
    {
        Map.Entry<String, String> exAndRk = mapTypeToExchangeAndRoutingKey(event.getType());

        if (exAndRk == null)
            throw new IllegalArgumentException("Unknown outbox event type");

        Object payload = objectMapper.treeToValue(event.getPayload(), Object.class);

        CorrelationData correlationData = new CorrelationData(event.getId().toString());

        rabbitTemplate.convertAndSend(
            exAndRk.getKey(),
            exAndRk.getValue(),
            payload,
            message -> {
                message.getMessageProperties().setMessageId(event.getId().toString());
                return message;
            },
            correlationData
        );

        CorrelationData.Confirm confirm = correlationData.getFuture().get(10, TimeUnit.SECONDS);

        if (!confirm.isAck())
            throw new IllegalStateException("RabbitMQ negatively acknowledged outbox event: " + confirm.getReason());

        if (correlationData.getReturned() != null)
            throw new IllegalStateException("RabbitMQ returned unroutable outbox event");
    }

    private Map.Entry<String, String> mapTypeToExchangeAndRoutingKey (OutboxEventType type)
    {
        if (type == OutboxEventType.ACCOUNT_OPERATION)
            return Map.entry(RabbitExchanges.ACCOUNT_OPERATION_EXCHANGE, RabbitRoutingKeys.ACCOUNT_OPERATION_ROUTING_KEY);

        return null;
    }
}
