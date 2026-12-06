package online.springshop.api.modules.messaging.infrastructure.persistence.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import online.springshop.api.modules.messaging.application.model.OutboxEvent;
import online.springshop.api.modules.messaging.application.model.OutboxEventType;
import online.springshop.api.modules.messaging.infrastructure.persistence.entity.OutboxEventEntity;
import online.springshop.api.testsupport.AbstractSpringUnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Outbox event mapper tests")
@Import({OutboxEventMapperImpl.class, ObjectMapper.class})
class OutboxEventMapperTest extends AbstractSpringUnitTest
{
    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OutboxEventMapper mapper;

    record Payload (
        UUID id
    )
    {

    }

    @Nested
    @DisplayName("Model to entity mapping tests")
    class ModelToEntityTests
    {
        @Test
        @DisplayName("Should map model to entity")
        void shouldMapModelToEntity () throws JsonProcessingException
        {
            Instant now = Instant.now();
            Payload payload = new Payload(UUID.randomUUID());

            OutboxEvent model = new OutboxEvent(
                UUID.randomUUID(),
                OutboxEventType.ACCOUNT_OPERATION,
                1,
                1,
                now,
                now.plusSeconds(30),
                now.plusSeconds(60),
                objectMapper.valueToTree(payload)
            );

            OutboxEventEntity entity = mapper.toEntity(model);

            assertNotNull(entity);
            assertEquals(model.getId(), entity.getId());
            assertEquals(model.getType(), entity.getType());
            assertEquals(model.getVersion(), entity.getVersion());
            assertEquals(model.getAttempts(), entity.getAttempts());
            assertEquals(model.getOccurredAt(), entity.getOccurredAt());
            assertEquals(model.getLastError(), entity.getLastError());
            assertEquals(model.getPublishedAt(), entity.getPublishedAt());

            assertEquals(payload, objectMapper.treeToValue(entity.getPayload(), Payload.class));
        }

        @Test
        @DisplayName("Should return null when model is null")
        void shouldReturnNullWhenModelIsNull ()
        {
            assertNull(mapper.toEntity(null));
        }
    }

    @Nested
    @DisplayName("Entity to model mapping tests")
    class EntityToModelMappingTests
    {
        @Test
        @DisplayName("Should map entity to model")
        void shouldMapEntityToModel () throws JsonProcessingException
        {
            Instant now = Instant.now();
            Payload payload = new Payload(UUID.randomUUID());

            OutboxEventEntity entity = new OutboxEventEntity(
                UUID.randomUUID(),
                OutboxEventType.ACCOUNT_OPERATION,
                1,
                2,
                now,
                now.plusSeconds(30),
                now.plusSeconds(60),
                objectMapper.valueToTree(payload)
            );

            OutboxEvent model = mapper.toModel(entity);

            assertNotNull(model);
            assertEquals(entity.getId(), model.getId());
            assertEquals(entity.getType(), model.getType());
            assertEquals(entity.getVersion(), model.getVersion());
            assertEquals(entity.getAttempts(), model.getAttempts());
            assertEquals(entity.getOccurredAt(), model.getOccurredAt());
            assertEquals(entity.getLastError(), model.getLastError());
            assertEquals(entity.getPublishedAt(), model.getPublishedAt());

            assertEquals(payload, objectMapper.treeToValue(model.getPayload(), Payload.class));
        }

        @Test
        @DisplayName("Should return null when entity is null")
        void shouldReturnNullWhenEntityIsNull ()
        {
            assertNull(mapper.toModel(null));
        }
    }
}
