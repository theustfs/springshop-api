package online.springshop.api.modules.auth.domain.session;

import lombok.Getter;
import online.springshop.api.modules.auth.domain.session.policy.SessionPolicy;
import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents one account's refresh-token session, including its device metadata and lifecycle timestamps.
 * A new session uses {@link SessionPolicy#SESSION_DURATION} as its lifetime.
 */
@Getter
public final class Session
{
    private final EncodedRefreshToken encodedRefreshToken;
    private final UUID accountId;
    private final DeviceInfo deviceInfo;
    private final Instant createdAt;
    private final Instant expiresAt;
    private Instant revokedAt;

    private Session (
        EncodedRefreshToken encodedRefreshToken,
        UUID accountId,
        DeviceInfo deviceInfo,
        Instant createdAt,
        Instant expiresAt,
        Instant revokedAt
    )
    {
        this.accountId = Objects.requireNonNull(accountId, "Session account ID must not be null");
        this.encodedRefreshToken = Objects.requireNonNull(encodedRefreshToken, "Session encoded refresh token must not be null");
        this.deviceInfo = Objects.requireNonNull(deviceInfo, "Session device info must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "Session created at must not be null");
        this.expiresAt = Objects.requireNonNull(expiresAt, "Session expires at must not be null");
        this.revokedAt = revokedAt;
    }

    /**
     * Creates a session beginning at the instant supplied by {@code clock}.
     * Its expiration is calculated from {@link SessionPolicy#SESSION_DURATION}.
     * @param accountId the account ID that this session belongs to
     * @param encodedRefreshToken encoded refresh token
     * @param deviceInfo device info from the device that started this session
     * @param clock clock used to determine the moment the session was created
     * @return new {@code Session}
     * @throws NullPointerException if any argument is {@code null}
     */
    public static Session from (
        EncodedRefreshToken encodedRefreshToken,
        UUID accountId,
        DeviceInfo deviceInfo,
        Clock clock
    )
    {
        if (clock == null)
            throw new NullPointerException("Clock must not be null");

        Instant createdAt = clock.instant();
        Instant expiresAt = createdAt.plus(SessionPolicy.SESSION_DURATION);

        return new Session(
            encodedRefreshToken,
            accountId,
            deviceInfo,
            createdAt,
            expiresAt,
            null
        );
    }

    /**
     * Rehydrates a session from persisted state without recalculating its timestamps.
     * @param accountId the account ID that this session belongs to
     * @param encodedRefreshToken encoded refresh token
     * @param deviceInfo device info from the device that started this session
     * @param createdAt the moment when the session was created
     * @param expiresAt the moment when the session will expire
     * @param revokedAt the moment when the session was revoked
     * @return restored {@code Session}
     * @throws IllegalArgumentException if expiration precedes creation, or if a non-null revocation time is
     *         before creation or at/after expiration
     * @throws NullPointerException if any parameter other than revokedAt are null
     */
    public static Session restore (
        EncodedRefreshToken encodedRefreshToken,
        UUID accountId,
        DeviceInfo deviceInfo,
        Instant createdAt,
        Instant expiresAt,
        Instant revokedAt
    )
    {
        Session session = new Session(
            encodedRefreshToken,
            accountId,
            deviceInfo,
            createdAt,
            expiresAt,
            revokedAt
        );

        if (expiresAt.isBefore(createdAt))
            throw new IllegalArgumentException("Session expired at must not be before created at");

        if (revokedAt != null && !revokedAt.isBefore(expiresAt))
            throw new IllegalArgumentException("Session revoked at must be before expires at");

        if (revokedAt != null && revokedAt.isBefore(createdAt))
            throw new IllegalArgumentException("Session revoked at must not be before created at");

        return session;
    }

    /**
     * Records the instant supplied by {@code clock} as this session's revocation time.
     * Calling this method again replaces the previously recorded revocation time.
     * @param clock clock used to determine the instant of the revocation
     */
    public void revoke (Clock clock)
    {
        if (clock == null)
            throw new NullPointerException("Clock must not be null");

        this.revokedAt = clock.instant();
    }

    /**
     * Reports whether this session has a recorded revocation time.
     * @return {@code true} when this session has been revoked
     */
    public boolean isRevoked ()
    {
        return revokedAt != null;
    }

    /**
     * Checks whether this session has reached its expiration time.
     * The session is expired when the current instant is equal to or after {@code expiresAt}.
     * @param clock clock used to determine the current instant
     * @return {@code true} when the current instant is at or after expiration
     * @throws NullPointerException if {@code clock} is {@code null}
     */
    public boolean isExpired (Clock clock)
    {
        if (clock == null)
            throw new NullPointerException("Clock must not be null");

        return !clock.instant().isBefore(expiresAt);
    }

    @Override
    public boolean equals (Object object)
    {
        if (this == object)
            return true;

        if (!(object instanceof Session that))
            return false;

        return encodedRefreshToken.equals(that.encodedRefreshToken);
    }

    @Override
    public int hashCode ()
    {
        return encodedRefreshToken.hashCode();
    }
}
