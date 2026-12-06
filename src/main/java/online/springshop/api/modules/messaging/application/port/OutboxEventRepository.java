package online.springshop.api.modules.messaging.application.port;

import online.springshop.api.modules.messaging.application.model.OutboxEvent;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutboxEventRepository
{
    /**
     * Persists a new outbox event or updates an existing event.
     * The caller's transaction determines whether this write is atomic with related business changes.
     *
     * @param event event to persist
     */
    void save (OutboxEvent event);

    /**
     * Finds an event by its identifier without acquiring a database lock.
     *
     * @param id event identifier
     * @return the event when one exists
     */
    Optional<OutboxEvent> findById (UUID id);

    /**
     * Finds an event by its identifier and acquires a pessimistic write lock on its row.
     * The lock is held until the surrounding transaction completes.
     *
     * @param id event identifier
     * @return the locked event when one exists
     */
    Optional<OutboxEvent> findByIdAndLock (UUID id);

    /**
     * Finds up to {@code batchSize} unpublished events, acquiring pessimistic write locks and
     * skipping rows locked by other transactions. The locks are held until the surrounding
     * transaction completes.
     *
     * @param batchSize maximum number of events to return
     * @return the selected unpublished events
     */
    List<OutboxEvent> findUnpublishedOutboxEvents (int batchSize);

    /**
     * Deletes up to {@code batchSize} events whose publication time is strictly before
     * {@code threshold}. Rows locked by other transactions are skipped.
     *
     * @param threshold exclusive upper bound for publication time
     * @param batchSize maximum number of events to delete
     * @return the number of deleted events
     */
    int deletePublishedEvents (Instant threshold, int batchSize);
}
