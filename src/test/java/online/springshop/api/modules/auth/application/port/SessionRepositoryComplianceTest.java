package online.springshop.api.modules.auth.application.port;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.LockTimeoutException;
import online.springshop.api.modules.auth.domain.session.Session;
import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;
import online.springshop.api.modules.auth.infrastructure.persistence.entity.SessionEntity;
import online.springshop.api.modules.auth.infrastructure.persistence.mapper.SessionMapperImpl;
import online.springshop.api.modules.auth.infrastructure.persistence.repository.SessionRepositoryJpaAdapter;
import online.springshop.api.testsupport.AbstractDataJpaTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@Import({
    SessionRepositoryJpaAdapter.class,
    SessionMapperImpl.class
})
@DisplayName("Session repository compliance tests")
class SessionRepositoryComplianceTest extends AbstractDataJpaTest
{
    @Autowired
    private SessionRepository repository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private EntityManager entityManager;

    private final List<Session> sessionSavedInSeparateTransactions = new ArrayList<>();

    private static final Instant NOW = Instant.now();
    private static final DeviceInfo DEVICE_INFO = new DeviceInfo(
        "Firefox",
        "Browser",
        "Linux"
    );

    private Session createSession (
        UUID accountId,
        Instant expiresAt,
        Instant revokedAt
    )
    {
        return Session.restore(
            EncodedRefreshToken.from(UUID.randomUUID().toString()),
            accountId,
            DEVICE_INFO,
            NOW,
            expiresAt,
            revokedAt
        );
    }

    private void saveInSeparateTransaction (Session session)
    {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        transaction.executeWithoutResult(s -> repository.save(session));

        sessionSavedInSeparateTransactions.add(session);
    }

    private SessionEntity acquireLock (String id)
    {
        return entityManager.find(
            SessionEntity.class,
            id,
            LockModeType.PESSIMISTIC_WRITE,
            Map.of("jakarta.persistence.lock.timeout", 0)
        );
    }

    private void assertLockAndDelete (
        List<Session> sessionsToDelete,
        Runnable deleteFunction
    ) throws Exception
    {
        ExecutorService executorService = Executors.newSingleThreadExecutor();
        CountDownLatch lockLatch = new CountDownLatch(1);
        CountDownLatch releaseLatch = new CountDownLatch(1);

        Future<?> lockFuture = executorService.submit(() ->
        {
            TransactionTemplate lockTransaction = new TransactionTemplate(transactionManager);
            lockTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

            lockTransaction.executeWithoutResult(status ->
            {
                // execute the function that executes the lock
                deleteFunction.run();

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
                () ->
                {
                    for (Session session : sessionsToDelete)
                        acquireLock(session.getEncodedRefreshToken().getValue());
                }
            );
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
                executorService.shutdownNow();
            }
        }
    }

    private void assertDeleteSkipLocked (
        Session sessionToLock,
        Runnable deleteFunction
    ) throws Exception
    {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch lockLatch = new CountDownLatch(1);
        CountDownLatch releaseLatch = new CountDownLatch(1);

        Future<?> lockFuture = executor.submit(() -> {
            TransactionTemplate lockTransaction = new TransactionTemplate(transactionManager);
            lockTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

            lockTransaction.executeWithoutResult(s ->
            {
                SessionEntity entity = entityManager.find(
                    SessionEntity.class,
                    sessionToLock.getEncodedRefreshToken().getValue(),
                    LockModeType.PESSIMISTIC_WRITE,
                    Map.of("jakarta.persistence.lock.timeout", 0)
                );
                assertNotNull(entity, "Failed to acquire row lock");

                lockLatch.countDown();

                try
                {
                    if (!releaseLatch.await(5, TimeUnit.SECONDS))
                        throw new AssertionError("Timeout waiting to release lock");
                }
                catch (InterruptedException ex)
                {
                    Thread.currentThread().interrupt();

                    throw new RuntimeException(ex);
                }
            });
        });

        try
        {
            assertTrue(lockLatch.await(5, TimeUnit.SECONDS), "Timed out waiting to acquire row lock");

            Future<?> deleteFuture = executor.submit(() -> {
                TransactionTemplate deleteTransaction = new TransactionTemplate(transactionManager);
                deleteTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

                deleteTransaction.executeWithoutResult(s -> deleteFunction.run());
            });

            deleteFuture.get(5, TimeUnit.SECONDS);
        }
        catch (InterruptedException ex)
        {
            Thread.currentThread().interrupt();
            throw new RuntimeException(ex);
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
        @DisplayName("Should save session")
        void shouldSaveSession ()
        {
            Session session = createSession(UUID.randomUUID(), NOW.plusSeconds(60), NOW.plusSeconds(30));

            repository.save(session);

            Session savedSession = repository.findByEncodedRefreshToken(session.getEncodedRefreshToken()).orElseThrow();

            assertNotNull(savedSession);
            assertEquals(session.getEncodedRefreshToken(), savedSession.getEncodedRefreshToken());
            assertEquals(session.getAccountId(), savedSession.getAccountId());

            assertEquals(session.getDeviceInfo().agentName(), savedSession.getDeviceInfo().agentName());
            assertEquals(session.getDeviceInfo().layoutEngine(), savedSession.getDeviceInfo().layoutEngine());
            assertEquals(session.getDeviceInfo().operatingSystem(), savedSession.getDeviceInfo().operatingSystem());

            assertEquals(session.getCreatedAt(), savedSession.getCreatedAt());
            assertEquals(session.getExpiresAt(), savedSession.getExpiresAt());
            assertEquals(session.getRevokedAt(), savedSession.getRevokedAt());
        }

        @Test
        @DisplayName("Should update session")
        void shouldUpdateSession ()
        {
            Session session = createSession(UUID.randomUUID(), NOW.plusSeconds(60), null);
            repository.save(session);
            Session savedSession = repository.findByEncodedRefreshToken(session.getEncodedRefreshToken()).orElseThrow();

            Clock clock = Clock.fixed(NOW.plusSeconds(30), ZoneOffset.UTC);
            savedSession.revoke(clock);

            repository.save(savedSession);

            Session updatedSession = repository.findByEncodedRefreshToken(session.getEncodedRefreshToken()).orElseThrow();

            assertNotNull(updatedSession);
            assertEquals(clock.instant(), updatedSession.getRevokedAt());
        }
    }

    @Nested
    @DisplayName("Search by account id tests")
    class SearchByAccountIdTests
    {
        @Test
        @DisplayName("Should find all sessions related to account ID")
        void shouldFindAllSessionsRelatedToAccountID ()
        {
            UUID accountId1 = UUID.randomUUID();
            UUID accountId2 = UUID.randomUUID();

            Session session1 = createSession(accountId1, NOW.plusSeconds(60), null);
            Session session2 = createSession(accountId1, NOW.plusSeconds(60), null);
            Session session3 = createSession(accountId2, NOW.plusSeconds(60), null);

            repository.save(session1);
            repository.save(session2);
            repository.save(session3);

            List<Session> sessions = repository.findByAccountId(accountId1);

            assertEquals(2, sessions.size());
            assertTrue(sessions.contains(session1));
            assertTrue(sessions.contains(session2));
            assertFalse(sessions.contains(session3));
        }
    }

    @Nested
    @DisplayName("Delete old expired sessions tests")
    class DeleteOldExpiredSessionsTests
    {
        @AfterTransaction
        public void cleanUpDatabase ()
        {
            TransactionTemplate transaction = new TransactionTemplate(transactionManager);
            transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

            transaction.executeWithoutResult(s -> {
                for (Session session : sessionSavedInSeparateTransactions)
                    entityManager.createQuery("DELETE FROM SessionEntity se WHERE se.encodedRefreshToken = :id")
                        .setParameter("id", session.getEncodedRefreshToken().getValue())
                        .executeUpdate();

                entityManager.clear();
            });

            sessionSavedInSeparateTransactions.clear();
        }

        @Test
        @DisplayName("Should delete old expired rows")
        void shouldDeleteOldExpiredRows ()
        {
            Session session1 = createSession(UUID.randomUUID(), NOW.plusSeconds(10), null);
            Session session2 = createSession(UUID.randomUUID(), NOW.plusSeconds(20), null);
            Session session3 = createSession(UUID.randomUUID(), NOW.plusSeconds(30), null);
            Session session4 = createSession(UUID.randomUUID(), NOW.plusSeconds(40), null);

            saveInSeparateTransaction(session1);
            saveInSeparateTransaction(session2);
            saveInSeparateTransaction(session3);
            saveInSeparateTransaction(session4);

            int deletedRows = repository.deleteOldExpiredSessions(NOW.plusSeconds(30), 3);

            assertEquals(2, deletedRows);
            assertTrue(repository.findByEncodedRefreshToken(session1.getEncodedRefreshToken()).isEmpty());
            assertTrue(repository.findByEncodedRefreshToken(session2.getEncodedRefreshToken()).isEmpty());
            assertTrue(repository.findByEncodedRefreshToken(session3.getEncodedRefreshToken()).isPresent());
            assertTrue(repository.findByEncodedRefreshToken(session4.getEncodedRefreshToken()).isPresent());

        }

        @Test
        @DisplayName("Should lock and delete rows")
        void shouldLockAndDeleteRows () throws Exception
        {
            Session session1 = createSession(UUID.randomUUID(), NOW.plusSeconds(30), null);
            Session session2 = createSession(UUID.randomUUID(), NOW.plusSeconds(30), null);
            Session session3 = createSession(UUID.randomUUID(), NOW.plusSeconds(30), null);

            saveInSeparateTransaction(session1);
            saveInSeparateTransaction(session2);
            saveInSeparateTransaction(session3);

            assertLockAndDelete(
                List.of(session1, session2, session3),
                () -> repository.deleteOldExpiredSessions(NOW.plusSeconds(40), 3)
            );
        }

        @Test
        @DisplayName("Should skip locked rows")
        void shouldSkipLockedRows () throws Exception
        {
            Session session1 = createSession(UUID.randomUUID(), NOW.plusSeconds(30), null);
            Session session2 = createSession(UUID.randomUUID(), NOW.plusSeconds(30), null);
            Session session3 = createSession(UUID.randomUUID(), NOW.plusSeconds(30), null);

            saveInSeparateTransaction(session1);
            saveInSeparateTransaction(session2);
            saveInSeparateTransaction(session3);

            assertDeleteSkipLocked(
                session1,
                () -> repository.deleteOldExpiredSessions(NOW.plusSeconds(40), 3)
            );

            assertTrue(repository.findByEncodedRefreshToken(session1.getEncodedRefreshToken()).isPresent());
            assertTrue(repository.findByEncodedRefreshToken(session2.getEncodedRefreshToken()).isEmpty());
            assertTrue(repository.findByEncodedRefreshToken(session3.getEncodedRefreshToken()).isEmpty());
        }
    }

    @Nested
    @DisplayName("Delete old revoked sessions tests")
    class DeleteOldRevokedSessionsTests
    {
        @AfterTransaction
        public void cleanUpDatabase ()
        {
            TransactionTemplate transaction = new TransactionTemplate(transactionManager);
            transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

            transaction.executeWithoutResult(s -> {
                for (Session session : sessionSavedInSeparateTransactions)
                    entityManager.createQuery("DELETE FROM SessionEntity se WHERE se.encodedRefreshToken = :id")
                        .setParameter("id", session.getEncodedRefreshToken().getValue())
                        .executeUpdate();

                entityManager.clear();
            });

            sessionSavedInSeparateTransactions.clear();
        }

        @Test
        @DisplayName("Should delete old revoked rows")
        void shouldDeleteOldRevokedRows ()
        {
            Session session1 = createSession(UUID.randomUUID(), NOW.plusSeconds(60), NOW.plusSeconds(20));
            Session session2 = createSession(UUID.randomUUID(), NOW.plusSeconds(60), NOW.plusSeconds(30));
            Session session3 = createSession(UUID.randomUUID(), NOW.plusSeconds(60), NOW.plusSeconds(40));
            Session session4 = createSession(UUID.randomUUID(), NOW.plusSeconds(60), NOW.plusSeconds(50));

            saveInSeparateTransaction(session1);
            saveInSeparateTransaction(session2);
            saveInSeparateTransaction(session3);
            saveInSeparateTransaction(session4);

            int deletedRows = repository.deleteOldRevokedSessions(NOW.plusSeconds(35), 4);

            assertEquals(2, deletedRows);
            assertTrue(repository.findByEncodedRefreshToken(session1.getEncodedRefreshToken()).isEmpty());
            assertTrue(repository.findByEncodedRefreshToken(session2.getEncodedRefreshToken()).isEmpty());
            assertTrue(repository.findByEncodedRefreshToken(session3.getEncodedRefreshToken()).isPresent());
            assertTrue(repository.findByEncodedRefreshToken(session4.getEncodedRefreshToken()).isPresent());
        }

        @Test
        @DisplayName("Should lock and delete rows")
        void shouldLockAndDeleteRows () throws Exception
        {
            Session session1 = createSession(UUID.randomUUID(), NOW.plusSeconds(60), NOW.plusSeconds(30));
            Session session2 = createSession(UUID.randomUUID(), NOW.plusSeconds(60), NOW.plusSeconds(30));
            Session session3 = createSession(UUID.randomUUID(), NOW.plusSeconds(60), NOW.plusSeconds(30));

            saveInSeparateTransaction(session1);
            saveInSeparateTransaction(session2);
            saveInSeparateTransaction(session3);

            assertLockAndDelete(
                List.of(session1, session2, session3),
                () -> repository.deleteOldRevokedSessions(NOW.plusSeconds(40), 3)
            );
        }

        @Test
        @DisplayName("Should skip locked rows")
        void shouldSkipLockedRows () throws Exception
        {
            Session session1 = createSession(UUID.randomUUID(), NOW.plusSeconds(60), NOW.plusSeconds(30));
            Session session2 = createSession(UUID.randomUUID(), NOW.plusSeconds(70), NOW.plusSeconds(20));
            Session session3 = createSession(UUID.randomUUID(), NOW.plusSeconds(80), NOW.plusSeconds(10));

            saveInSeparateTransaction(session1);
            saveInSeparateTransaction(session2);
            saveInSeparateTransaction(session3);

            assertDeleteSkipLocked(
                session1,
                () -> repository.deleteOldRevokedSessions(NOW.plusSeconds(40), 3)
            );

            assertTrue(repository.findByEncodedRefreshToken(session1.getEncodedRefreshToken()).isPresent());
            assertTrue(repository.findByEncodedRefreshToken(session2.getEncodedRefreshToken()).isEmpty());
            assertTrue(repository.findByEncodedRefreshToken(session3.getEncodedRefreshToken()).isEmpty());
        }
    }
}
