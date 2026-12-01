package online.springshop.api.modules.auth.domain.session;

import online.springshop.api.modules.auth.domain.session.policy.SessionPolicy;
import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Session tests")
class SessionTest
{
    private static final UUID ACCOUNT_ID = UUID.fromString("019b76da-a000-7000-8000-000000000001");
    private static final EncodedRefreshToken TOKEN = EncodedRefreshToken.from("encoded-refresh-token");
    private static final DeviceInfo DEVICE_INFO = new DeviceInfo("Browser", "Engine", "OS");
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");

    private Session createSession (Clock clock)
    {
        return Session.from(TOKEN, ACCOUNT_ID, DEVICE_INFO, clock);
    }

    private Session restoreSession (Instant expiresAt, Instant revokedAt)
    {
        return Session.restore(TOKEN, ACCOUNT_ID, DEVICE_INFO, CREATED_AT, expiresAt, revokedAt);
    }

    @Nested
    @DisplayName("Creation tests")
    class CreationTests
    {
        @Test
        @DisplayName("Should create a session with policy expiration")
        void shouldCreateSessionWithPolicyExpiration ()
        {
            Session session = createSession(Clock.fixed(CREATED_AT, ZoneOffset.UTC));

            assertEquals(ACCOUNT_ID, session.getAccountId());
            assertEquals(TOKEN, session.getEncodedRefreshToken());
            assertEquals(DEVICE_INFO, session.getDeviceInfo());
            assertEquals(CREATED_AT, session.getCreatedAt());
            assertEquals(CREATED_AT.plus(SessionPolicy.SESSION_DURATION), session.getExpiresAt());
            assertNull(session.getRevokedAt());
        }

        @Test
        @DisplayName("Should reject a null required argument")
        void shouldRejectNullRequiredArguments ()
        {
            Clock clock = Clock.fixed(CREATED_AT, ZoneOffset.UTC);

            assertAll(
                () -> assertThrows(NullPointerException.class, () -> Session.from(null, ACCOUNT_ID, DEVICE_INFO, clock)),
                () -> assertThrows(NullPointerException.class, () -> Session.from(TOKEN, null, DEVICE_INFO, clock)),
                () -> assertThrows(NullPointerException.class, () -> Session.from(TOKEN, ACCOUNT_ID, null, clock)),
                () -> assertThrows(NullPointerException.class, () -> Session.from(TOKEN, ACCOUNT_ID, DEVICE_INFO, null))
            );
        }
    }

    @Nested
    @DisplayName("Restoration tests")
    class RestorationTests
    {
        @Test
        @DisplayName("Should restore persisted state")
        void shouldRestorePersistedState ()
        {
            Instant expiresAt = CREATED_AT.plus(SessionPolicy.SESSION_DURATION);
            Instant revokedAt = CREATED_AT.plusSeconds(60);

            Session session = restoreSession(expiresAt, revokedAt);

            assertEquals(ACCOUNT_ID, session.getAccountId());
            assertEquals(TOKEN, session.getEncodedRefreshToken());
            assertEquals(DEVICE_INFO, session.getDeviceInfo());
            assertEquals(CREATED_AT, session.getCreatedAt());
            assertEquals(expiresAt, session.getExpiresAt());
            assertEquals(revokedAt, session.getRevokedAt());
        }

        @Test
        @DisplayName("Should allow equal creation and expiration times")
        void shouldAllowEqualCreationAndExpirationTimes ()
        {
            Session session = restoreSession(CREATED_AT, null);

            assertEquals(CREATED_AT, session.getExpiresAt());
        }

        @Test
        @DisplayName("Should reject expiration before creation")
        void shouldRejectExpirationBeforeCreation ()
        {
            assertThrows(
                IllegalArgumentException.class,
                () -> restoreSession(CREATED_AT.minusNanos(1), null)
            );
        }

        @Test
        @DisplayName("Should reject revocation before creation or at or after expiration")
        void shouldRejectInvalidRevocationTimes ()
        {
            Instant expiresAt = CREATED_AT.plusSeconds(60);

            assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                    () -> restoreSession(expiresAt, CREATED_AT.minusNanos(1))),
                () -> assertThrows(IllegalArgumentException.class,
                    () -> restoreSession(expiresAt, expiresAt)),
                () -> assertThrows(IllegalArgumentException.class,
                    () -> restoreSession(expiresAt, expiresAt.plusNanos(1)))
            );
        }

        @Test
        @DisplayName("Should reject null required state")
        void shouldRejectNullRequiredState ()
        {
            Instant expiresAt = CREATED_AT.plusSeconds(60);

            assertAll(
                () -> assertThrows(NullPointerException.class,
                    () -> Session.restore(null, ACCOUNT_ID, DEVICE_INFO, CREATED_AT, expiresAt, null)),
                () -> assertThrows(NullPointerException.class,
                    () -> Session.restore(TOKEN, null, DEVICE_INFO, CREATED_AT, expiresAt, null)),
                () -> assertThrows(NullPointerException.class,
                    () -> Session.restore(TOKEN, ACCOUNT_ID, null, CREATED_AT, expiresAt, null)),
                () -> assertThrows(NullPointerException.class,
                    () -> Session.restore(TOKEN, ACCOUNT_ID, DEVICE_INFO, null, expiresAt, null)),
                () -> assertThrows(NullPointerException.class,
                    () -> Session.restore(TOKEN, ACCOUNT_ID, DEVICE_INFO, CREATED_AT, null, null))
            );
        }
    }

    @Nested
    @DisplayName("Lifecycle tests")
    class LifecycleTests
    {
        @Test
        @DisplayName("Should report not expired before expiration")
        void shouldReportNotExpiredBeforeExpiration ()
        {
            Session session = createSession(Clock.fixed(CREATED_AT, ZoneOffset.UTC));

            assertFalse(session.isExpired(Clock.fixed(session.getExpiresAt().minusNanos(1), ZoneOffset.UTC)));
        }

        @Test
        @DisplayName("Should report expired at and after expiration")
        void shouldReportExpiredAtAndAfterExpiration ()
        {
            Session session = createSession(Clock.fixed(CREATED_AT, ZoneOffset.UTC));

            assertFalse(session.isExpired(Clock.fixed(session.getExpiresAt().minusNanos(1), ZoneOffset.UTC)));
            assertTrue(session.isExpired(Clock.fixed(session.getExpiresAt(), ZoneOffset.UTC)));
            assertTrue(session.isExpired(Clock.fixed(session.getExpiresAt().plusNanos(1), ZoneOffset.UTC)));
        }

        @Test
        @DisplayName("Should report whether a revocation time is recorded")
        void shouldReportWhetherRevocationTimeIsRecorded ()
        {
            Session session = createSession(Clock.fixed(CREATED_AT, ZoneOffset.UTC));
            Instant revokedAt = CREATED_AT.plusSeconds(30);
            assertFalse(session.isRevoked());
            session.revoke(Clock.fixed(revokedAt, ZoneOffset.UTC));

            assertEquals(revokedAt, session.getRevokedAt());
            assertTrue(session.isRevoked());
        }

        @Test
        @DisplayName("Should replace the revocation time when revoked again")
        void shouldReplaceRevocationTime ()
        {
            Session session = createSession(Clock.fixed(CREATED_AT, ZoneOffset.UTC));
            Instant firstRevocation = CREATED_AT.plusSeconds(10);
            Instant secondRevocation = CREATED_AT.plusSeconds(20);

            session.revoke(Clock.fixed(firstRevocation, ZoneOffset.UTC));
            session.revoke(Clock.fixed(secondRevocation, ZoneOffset.UTC));

            assertEquals(secondRevocation, session.getRevokedAt());
        }

        @Test
        @DisplayName("Should reject a null clock")
        void shouldRejectNullClock ()
        {
            Session session = createSession(Clock.fixed(CREATED_AT, ZoneOffset.UTC));

            assertAll(
                () -> assertThrows(NullPointerException.class, () -> session.revoke(null)),
                () -> assertThrows(NullPointerException.class, () -> session.isExpired(null))
            );
        }
    }

    @Nested
    @DisplayName("Equals and hash code tests")
    class EqualsAndHashCodeTests
    {
        @Test
        @DisplayName("Should use encoded refresh token as session identity")
        void shouldUseEncodedRefreshTokenAsIdentity ()
        {
            Session first = Session.from(TOKEN, ACCOUNT_ID, DEVICE_INFO, Clock.fixed(CREATED_AT, ZoneOffset.UTC));
            Session second = Session.from(
                TOKEN,
                UUID.fromString("019b76da-a000-7000-8000-000000000002"),
                new DeviceInfo("Other browser", "Other engine", "Other OS"),
                Clock.fixed(CREATED_AT.plusSeconds(5), ZoneOffset.UTC)
            );

            assertEquals(first, second);
            assertEquals(first.hashCode(), second.hashCode());
        }

        @Test
        @DisplayName("Should not be equal when encoded refresh tokens differ")
        void shouldNotBeEqualWhenEncodedRefreshTokensDiffer ()
        {
            Session first = Session.from(TOKEN, ACCOUNT_ID, DEVICE_INFO, Clock.fixed(CREATED_AT, ZoneOffset.UTC));
            Session second = Session.from(
                EncodedRefreshToken.from("different-encoded-refresh-token"),
                ACCOUNT_ID,
                DEVICE_INFO,
                Clock.fixed(CREATED_AT, ZoneOffset.UTC)
            );

            assertNotEquals(first, second);
        }

        @Test
        @DisplayName("Should keep the hash code stable when session state changes")
        void shouldKeepHashCodeStableWhenSessionStateChanges ()
        {
            Session session = Session.from(TOKEN, ACCOUNT_ID, DEVICE_INFO, Clock.fixed(CREATED_AT, ZoneOffset.UTC));
            int hashCode = session.hashCode();

            session.revoke(Clock.fixed(CREATED_AT.plusSeconds(1), ZoneOffset.UTC));

            assertEquals(hashCode, session.hashCode());
        }
    }
}
