package online.springshop.api.modules.messaging.application.usecase;

import com.fasterxml.jackson.databind.ObjectMapper;
import online.springshop.api.configuration.AppProperties;
import online.springshop.api.modules.messaging.application.model.OutboxEvent;
import online.springshop.api.modules.messaging.application.model.OutboxEventType;
import online.springshop.api.modules.messaging.application.port.OutboxEventPublisher;
import online.springshop.api.modules.messaging.application.port.OutboxEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Outbox event pull use case unit tests")
class OutboxEventPullUseCaseUnitTest
{
    private static final Instant NOW = Instant.parse("2026-12-06T12:00:00Z");

    @Mock
    private OutboxEventRepository repository;
    @Mock
    private OutboxEventPublisher publisher;
    @Mock
    private AppProperties appProperties;

    private OutboxEventPullUseCase useCase;
    private OutboxEvent event;

    @BeforeEach
    void setUp () throws Exception
    {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        useCase = new OutboxEventPullUseCase(repository, publisher, appProperties, clock);
        event = OutboxEvent.builder()
            .id(UUID.randomUUID())
            .type(OutboxEventType.ACCOUNT_OPERATION)
            .version(1)
            .payload(new ObjectMapper().readTree("{}"))
            .build();
        when(appProperties.OUTBOX()).thenReturn(new AppProperties.OUTBOX(10));
        when(repository.findUnpublishedOutboxEvents(10)).thenReturn(List.of(event));
    }

    @Test
    @DisplayName("Should mark and persist an event after publishing succeeds")
    void marksAndPersistsEventAfterPublisherSucceeds () throws Exception
    {
        useCase.pullEvents();

        assertEquals(NOW, event.getPublishedAt());
        assertEquals(0, event.getAttempts());
        verify(publisher).publish(event);
        verify(repository).save(event);
    }

    @Test
    @DisplayName("Should record an attempt and leave the event unpublished after publishing fails")
    void recordsAttemptAndLeavesEventUnpublishedAfterPublisherFails () throws Exception
    {
        doThrow(new IllegalStateException("publish failed")).when(publisher).publish(event);

        useCase.pullEvents();

        assertNull(event.getPublishedAt());
        assertEquals(1, event.getAttempts());
        assertEquals(NOW, event.getLastError());
        verify(repository).save(event);
    }
}
