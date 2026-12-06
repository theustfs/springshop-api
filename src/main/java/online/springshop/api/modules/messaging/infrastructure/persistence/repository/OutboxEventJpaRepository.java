package online.springshop.api.modules.messaging.infrastructure.persistence.repository;

import jakarta.persistence.LockModeType;
import online.springshop.api.modules.messaging.infrastructure.persistence.entity.OutboxEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OutboxEventJpaRepository extends JpaRepository<OutboxEventEntity, UUID>
{
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT oee FROM OutboxEventEntity oee WHERE oee.id = :id")
    Optional<OutboxEventEntity> findByIdAndLock (UUID id);

    @Query(value = """
    SELECT * FROM outbox_events
    WHERE published_at IS NULL
    FOR UPDATE SKIP LOCKED
    LIMIT :batchSize
    """,
    nativeQuery = true)
    List<OutboxEventEntity> findUnpublishedOutboxEvents (int batchSize);

    @Modifying
    @Query(value = """
    DELETE FROM outbox_events WHERE id IN (
        SELECT id FROM outbox_events
        WHERE published_at IS NOT NULL
        AND published_at < :threshold
        ORDER BY published_at
        FOR UPDATE SKIP LOCKED
        LIMIT :batchSize
    )
    """,
    nativeQuery = true)
    int deletePublishedOutboxEvents (Instant threshold, int batchSize);
}
