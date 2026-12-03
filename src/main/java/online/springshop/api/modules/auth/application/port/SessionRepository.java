package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.session.Session;
import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Persistence port for authentication sessions. */
public interface SessionRepository
{
    /** Persists the supplied session. */
    void save (Session session);

    /**
     * Finds a session by its encoded refresh token.
     * @param encodedRefreshToken session encoded refresh token
     * @return the session when present, or {@link Optional#empty()} otherwise
     */
    Optional<Session> findByEncodedRefreshToken (EncodedRefreshToken encodedRefreshToken);

    /**
     * Finds all sessions attached to the account with the provided ID.
     * @param accountId the account id that the session belongs to
     * @return the session when present, or {@link Optional#empty()} otherwise
     */
    List<Session> findByAccountId (UUID accountId);

    /**
     * Deletes old expired sessions from the database.
     * @param threshold instant threshold, records that expire before the threshold will be eligible for deletion
     * @param batchSize maximum number of rows affected by each iteration
     * @return the number of deleted rows
     */
    int deleteOldExpiredSessions (Instant threshold, int batchSize);

    /**
     * Deletes old revoked sessions from the database.
     * @param threshold instant threshold, records revoked before the threshold will be eligible for deletion
     * @param batchSize maximum number of rows affected by each iteration
     * @return the number of deleted rows
     */
    int deleteOldRevokedSessions (Instant threshold, int batchSize);
}
