package online.springshop.api.modules.auth.infrastructure.persistence.repository;

import online.springshop.api.modules.auth.infrastructure.persistence.entity.SessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface SessionJpaRepository extends JpaRepository<SessionEntity, String>
{
    List<SessionEntity> findAllByAccountId (UUID accountId);

    @Modifying
    @Query(value = """
    DELETE FROM sessions WHERE encoded_refresh_token IN (
        SELECT encoded_refresh_token FROM sessions
        WHERE expires_at < :threshold
        ORDER BY expires_at
        FOR UPDATE SKIP LOCKED
        LIMIT :batchSize
    )
    """,
    nativeQuery = true)
    int deleteOldExpiredSessions (Instant threshold, int batchSize);

    @Modifying
    @Query(value = """
    DELETE FROM sessions WHERE encoded_refresh_token IN (
        SELECT encoded_refresh_token FROM sessions
        WHERE revoked_at IS NOT NULL
        AND revoked_at < :threshold
        ORDER BY revoked_at
        FOR UPDATE SKIP LOCKED
        LIMIT :batchSize
    )
    """,
    nativeQuery = true)
    int deleteOldRevokedSessions (Instant threshold, int batchSize);
}
