package online.springshop.api.modules.messaging.application.port;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.LockTimeoutException;
import online.springshop.api.modules.messaging.application.model.OutboxEvent;
import online.springshop.api.modules.messaging.application.model.OutboxEventType;
import online.springshop.api.modules.messaging.infrastructure.persistence.entity.OutboxEventEntity;
import online.springshop.api.modules.messaging.infrastructure.persistence.mapper.OutboxEventMapperImpl;
import online.springshop.api.modules.messaging.infrastructure.persistence.repository.OutboxEventRepositoryJpaAdapter;
import online.springshop.api.testsupport.AbstractDataJpaTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

@Import({
    OutboxEventRepositoryJpaAdapter.class,
    OutboxEventMapperImpl.class,
    ObjectMapper.class
})
@DisplayName("Outbox event repository compliance tests")
class OutboxEventRepositoryComplianceTest extends AbstractDataJpaTest
{
    private static final Instant BASE_TIME = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    private OutboxEventRepository repository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ObjectMapper objectMapper;

    record Payload (UUID id, String label) {}

    @BeforeEach
    void cleanDatabase ()
    {
        entityManager.createQuery("DELETE FROM OutboxEventEntity").executeUpdate();

        entityManager.flush();
        entityManager.clear();
    }

    private OutboxEvent createEvent (Instant occurredAt, Instant publishedAt)
    {
        UUID id = UUID.randomUUID();

        return OutboxEvent.builder()
            .id(id)
            .type(OutboxEventType.ACCOUNT_OPERATION)
            .version(1)
            .occurredAt(occurredAt)
            .publishedAt(publishedAt)
            .payload(objectMapper.valueToTree(new Payload(id, "payload-" + id)))
            .build();
    }

    private void saveInSeparateTransaction (OutboxEvent event)
    {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        transaction.executeWithoutResult(status -> repository.save(event));
    }

    private OutboxEventEntity acquireLock (UUID id)
    {
        return entityManager.find(
            OutboxEventEntity.class,
            id,
            LockModeType.PESSIMISTIC_WRITE,
            Map.of("jakarta.persistence.lock.timeout", 0)
        );
    }

    private void assertSearchAndLock (OutboxEvent event, Consumer<OutboxEvent> searchFunction) throws Exception
    {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        CountDownLatch lockLatch = new CountDownLatch(1);
        CountDownLatch releaseLatch = new CountDownLatch(1);

        Future<?> lockFuture = executor.submit(() -> {
            TransactionTemplate transaction = new TransactionTemplate(transactionManager);
            transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

            transaction.executeWithoutResult(status -> {
                searchFunction.accept(event);
                lockLatch.countDown();

                try
                {
                    if (!releaseLatch.await(5, TimeUnit.SECONDS))
                        throw new AssertionError("Timeout waiting to release lock");
                }
                catch (InterruptedException e)
                {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            });
        });

        try
        {
            assertTrue(lockLatch.await(5, TimeUnit.SECONDS));

            assertThrows(
                LockTimeoutException.class,
                () -> {
                    TransactionTemplate transaction = new TransactionTemplate(transactionManager);
                    transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

                    transaction.executeWithoutResult(status -> acquireLock(event.getId()));
                });
        }
        finally
        {
            releaseLatch.countDown();

            try
            {
                lockFuture.get(5, TimeUnit.SECONDS);
            }
            finally
            {
                executor.shutdownNow();
            }
        }
    }

    private void whileRowIsLocked (OutboxEvent event, Runnable operation) throws Exception
    {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        CountDownLatch lockLatch = new CountDownLatch(1);
        CountDownLatch releaseLatch = new CountDownLatch(1);
        Future<?> lockFuture = executor.submit(() -> {
            TransactionTemplate transaction = new TransactionTemplate(transactionManager);
            transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            transaction.executeWithoutResult(status -> {
                assertNotNull(acquireLock(event.getId()));
                lockLatch.countDown();
                try
                {
                    if (!releaseLatch.await(5, TimeUnit.SECONDS))
                        throw new AssertionError("Timeout waiting to release lock");
                }
                catch (InterruptedException e)
                {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            });
        });

        try
        {
            assertTrue(lockLatch.await(5, TimeUnit.SECONDS));
            operation.run();
        }
        finally
        {
            releaseLatch.countDown();
            try
            {
                lockFuture.get(5, TimeUnit.SECONDS);
            }
            finally
            {
                executor.shutdownNow();
            }
        }
    }

    @Nested
    @DisplayName("Save and update tests")
    class SaveAndUpdateTests
    {
        @Test
        @DisplayName("Should persist and update an event")
        void shouldPersistAndUpdateEvent ()
        {
            OutboxEvent event = createEvent(BASE_TIME, null);
            repository.save(event);

            OutboxEvent saved = repository.findById(event.getId()).orElseThrow();
            assertEventFieldsMatch(event, saved);

            Clock clock = Clock.fixed(BASE_TIME.plusSeconds(30), ZoneOffset.UTC);
            saved.incrementAttempts(clock);
            repository.save(saved);

            OutboxEvent updated = repository.findById(event.getId()).orElseThrow();
            assertEventFieldsMatch(event, updated);
            assertEquals(1, updated.getAttempts());
            assertEquals(clock.instant(), updated.getLastError());
        }

        private void assertEventFieldsMatch (OutboxEvent expected, OutboxEvent actual)
        {
            assertEquals(expected.getId(), actual.getId());
            assertEquals(expected.getType(), actual.getType());
            assertEquals(expected.getVersion(), actual.getVersion());
            assertEquals(expected.getOccurredAt(), actual.getOccurredAt());
            assertEquals(expected.getPublishedAt(), actual.getPublishedAt());
            assertEquals(expected.getPayload(), actual.getPayload());
        }
    }

    @Nested
    @DisplayName("Find by id and lock tests")
    class FindByIdAndLockTests
    {
        @Test
        @DisplayName("Should return empty when an event does not exist")
        void shouldReturnEmptyForMissingEvent ()
        {
            assertTrue(repository.findById(UUID.randomUUID()).isEmpty());
            assertTrue(repository.findByIdAndLock(UUID.randomUUID()).isEmpty());
        }

        @Test
        @DisplayName("Should find and lock an event row")
        void shouldFindAndLockEventRow () throws Exception
        {
            OutboxEvent event = createEvent(BASE_TIME, null);
            saveInSeparateTransaction(event);
            assertSearchAndLock(event, locked -> assertTrue(repository.findByIdAndLock(locked.getId()).isPresent()));
        }
    }

    @Nested
    @DisplayName("Find unpublished events tests")
    class FindUnpublishedEventsTests
    {
        @Test
        @DisplayName("Should return only unpublished events within the batch size")
        void shouldReturnOnlyUnpublishedEventsWithinBatchSize ()
        {
            OutboxEvent unpublishedFirst = createEvent(BASE_TIME, null);
            OutboxEvent unpublishedSecond = createEvent(BASE_TIME.plusSeconds(1), null);
            OutboxEvent published = createEvent(BASE_TIME.plusSeconds(2), BASE_TIME.plusSeconds(3));
            saveInSeparateTransaction(unpublishedFirst);
            saveInSeparateTransaction(unpublishedSecond);
            saveInSeparateTransaction(published);

            List<OutboxEvent> batch = repository.findUnpublishedOutboxEvents(1);

            assertEquals(1, batch.size());
            assertNull(batch.get(0).getPublishedAt());
            assertTrue(List.of(unpublishedFirst.getId(), unpublishedSecond.getId()).contains(batch.get(0).getId()));
        }

        @Test
        @DisplayName("Should return no events when all events are published")
        void shouldReturnNoEventsWhenAllEventsArePublished ()
        {
            saveInSeparateTransaction(createEvent(BASE_TIME, BASE_TIME.plusSeconds(1)));
            assertTrue(repository.findUnpublishedOutboxEvents(10).isEmpty());
        }

        @Test
        @DisplayName("Should skip a locked unpublished event and return another event")
        void shouldSkipLockedUnpublishedEvent () throws Exception
        {
            OutboxEvent lockedEvent = createEvent(BASE_TIME, null);
            OutboxEvent availableEvent = createEvent(BASE_TIME.plusSeconds(1), null);
            saveInSeparateTransaction(lockedEvent);
            saveInSeparateTransaction(availableEvent);

            whileRowIsLocked(lockedEvent, () -> {
                List<OutboxEvent> batch = repository.findUnpublishedOutboxEvents(1);

                assertEquals(1, batch.size());
                assertEquals(availableEvent.getId(), batch.get(0).getId());
            });
        }
    }

    @Nested
    @DisplayName("Delete published events tests")
    class DeletePublishedEventsTests
    {
        @Test
        @DisplayName("Should delete only published events older than the threshold up to the batch size")
        void shouldDeleteOldPublishedEventsWithinBatchSize ()
        {
            OutboxEvent oldFirst = createEvent(BASE_TIME, BASE_TIME.plusSeconds(1));
            OutboxEvent oldSecond = createEvent(BASE_TIME.plusSeconds(1), BASE_TIME.plusSeconds(2));
            OutboxEvent atThreshold = createEvent(BASE_TIME.plusSeconds(2), BASE_TIME.plusSeconds(10));
            OutboxEvent unpublished = createEvent(BASE_TIME, null);

            saveInSeparateTransaction(oldFirst);
            saveInSeparateTransaction(oldSecond);
            saveInSeparateTransaction(atThreshold);
            saveInSeparateTransaction(unpublished);

            int deleted = repository.deletePublishedEvents(BASE_TIME.plusSeconds(10), 1);

            assertEquals(1, deleted);
            assertTrue(repository.findById(atThreshold.getId()).isPresent());
            assertTrue(repository.findById(unpublished.getId()).isPresent());
        }

        @Test
        @DisplayName("Should skip a locked published event and delete another event")
        void shouldSkipLockedPublishedEvent () throws Exception
        {
            OutboxEvent lockedEvent = createEvent(BASE_TIME, BASE_TIME.plusSeconds(1));
            OutboxEvent availableEvent = createEvent(BASE_TIME.plusSeconds(1), BASE_TIME.plusSeconds(2));
            saveInSeparateTransaction(lockedEvent);
            saveInSeparateTransaction(availableEvent);

            whileRowIsLocked(lockedEvent, () -> {
                int deleted = repository.deletePublishedEvents(BASE_TIME.plusSeconds(10), 1);

                assertEquals(1, deleted);
                assertTrue(repository.findById(lockedEvent.getId()).isPresent());
                assertTrue(repository.findById(availableEvent.getId()).isEmpty());
            });
        }
    }
}
