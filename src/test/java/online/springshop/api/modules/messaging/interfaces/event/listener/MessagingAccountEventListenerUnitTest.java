package online.springshop.api.modules.messaging.interfaces.event.listener;

import com.fasterxml.uuid.Generators;
import online.springshop.api.modules.messaging.application.port.MessagingEventRepository;
import online.springshop.api.modules.messaging.domain.event.MessagingEvent;
import online.springshop.api.modules.messaging.domain.event.MessagingEventStatus;
import online.springshop.api.modules.messaging.domain.event.exception.MessagingEventProcessingException;
import online.springshop.api.modules.messaging.interfaces.event.dispatcher.AccountOperationEventDispatcher;
import online.springshop.api.shared.event.account.AccountRegisteredEvent;
import online.springshop.api.shared.idempotency.IdempotencyKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Messaging account event listener unit tests")
class MessagingAccountEventListenerUnitTest
{
    @Mock
    private Clock appClock;

    @Mock
    private AccountOperationEventDispatcher dispatcher;

    @Mock
    private MessagingEventRepository messagingEventRepository;

    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private MessagingAccountEventListener listener;

    private static final Instant NOW = Instant.now();

    private MessagingEvent createMessagingEvent (
        IdempotencyKey id,
        MessagingEventStatus status
    )
    {
        return MessagingEvent.restore(
            id,
            status,
            NOW,
            NOW
        );
    }

    private AccountRegisteredEvent createAccountRegisteredEvent ()
    {
        return new AccountRegisteredEvent(
            new IdempotencyKey(Generators.timeBasedEpochGenerator().generate()),
            "test@example.com",
            "000000",
            Duration.ofMinutes(1)
        );
    }

    @Nested
    @DisplayName("Already existing message event tests")
    class AlreadyExistingMessageEventTests
    {
        @EnumSource(
            value = MessagingEventStatus.class,
            names = {"CREATED", "PROCESSING", "PROCESSED"}
        )
        @ParameterizedTest(name = "{index}: {0}")
        @DisplayName("Should do nothing when existing messaging event status is not FAILED")
        void shouldDoNothingWhenExistingMessagingEventStatusIsNotFailed (MessagingEventStatus status)
        {
            AccountRegisteredEvent event = createAccountRegisteredEvent();
            Optional<MessagingEvent> existingMessagingEvent = Optional.of(createMessagingEvent(
                event.getIdempotencyKey(),
                status
            ));

            when(messagingEventRepository.findByIdAndLock(event.getIdempotencyKey()))
                .thenReturn(existingMessagingEvent);

            listener.listen(event);

            verify(messagingEventRepository, times(1))
                .findByIdAndLock(event.getIdempotencyKey());
            verifyNoMoreInteractions(messagingEventRepository);
            verifyNoInteractions(dispatcher, transactionManager, appClock);
        }

        @Test
        @DisplayName("Should update messaging event status to FAILED and wrap exception when dispatcher fails")
        void shouldUpdateMessagingEventStatusToFailedAndWrapExceptionWhenDispatcherFails ()
        {
            AccountRegisteredEvent event = createAccountRegisteredEvent();
            MessagingEvent existingMessagingEvent = mock(MessagingEvent.class);

            doThrow(IllegalArgumentException.class)
                .when(dispatcher)
                .dispatch(any());
            when(messagingEventRepository.findByIdAndLock(event.getIdempotencyKey()))
                .thenReturn(Optional.of(existingMessagingEvent));
            when(existingMessagingEvent.getStatus())
                .thenReturn(MessagingEventStatus.FAILED);
            when(appClock.instant())
                .thenReturn(NOW);

            MessagingEventProcessingException exception = assertThrows(
                MessagingEventProcessingException.class,
                () -> listener.listen(event)
            );

            InOrder inOrder = Mockito.inOrder(dispatcher, messagingEventRepository, existingMessagingEvent);

            inOrder.verify(messagingEventRepository, times(1))
                .findByIdAndLock(event.getIdempotencyKey());
            inOrder.verify(existingMessagingEvent, times(1))
                .updateStatus(MessagingEventStatus.PROCESSING, appClock);
            inOrder.verify(messagingEventRepository, times(1))
                .save(existingMessagingEvent);

            inOrder.verify(dispatcher, times(1))
                .dispatch(event);
            inOrder.verify(existingMessagingEvent, times(1))
                .updateStatus(MessagingEventStatus.FAILED, appClock);
            inOrder.verify(messagingEventRepository, times(1))
                .save(existingMessagingEvent);
            assertEquals(IllegalArgumentException.class, exception.getCause().getClass());
        }

        @Test
        @DisplayName("Should update status to PROCESSING and dispatch event")
        void shouldUpdateStatusToProcessingAndDispatchEvent ()
        {
            AccountRegisteredEvent event = createAccountRegisteredEvent();
            MessagingEvent existingMessagingEvent = mock(MessagingEvent.class);

            doNothing()
                .when(dispatcher)
                .dispatch(any());
            when(messagingEventRepository.findByIdAndLock(event.getIdempotencyKey()))
                .thenReturn(Optional.of(existingMessagingEvent));
            when(existingMessagingEvent.getStatus())
                .thenReturn(MessagingEventStatus.FAILED);
            when(appClock.instant())
                .thenReturn(NOW);

            listener.listen(event);

            InOrder inOrder = Mockito.inOrder(dispatcher, messagingEventRepository, existingMessagingEvent);

            inOrder.verify(messagingEventRepository, times(1))
                .findByIdAndLock(event.getIdempotencyKey());
            inOrder.verify(existingMessagingEvent, times(1))
                .updateStatus(MessagingEventStatus.PROCESSING, appClock);
            inOrder.verify(messagingEventRepository, times(1))
                .save(existingMessagingEvent);

            inOrder.verify(dispatcher, times(1))
                .dispatch(event);
            inOrder.verify(existingMessagingEvent, times(1))
                .updateStatus(MessagingEventStatus.PROCESSED, appClock);
            inOrder.verify(messagingEventRepository, times(1))
                .save(existingMessagingEvent);
        }
    }

    @Nested
    @DisplayName("New message event tests")
    class NewMessageEventTests
    {
        @Test
        @DisplayName("Should do nothing when another listener already claimed the event")
        void shouldDoNothingWhenAnotherListenerAlreadyClaimedTheEvent ()
        {
            AccountRegisteredEvent event = createAccountRegisteredEvent();
            MessagingEvent newMessagingEvent = createMessagingEvent(
                event.getIdempotencyKey(),
                MessagingEventStatus.PROCESSING
            );

            when(messagingEventRepository.findByIdAndLock(event.getIdempotencyKey()))
                .thenReturn(Optional.empty());
            when(appClock.instant())
                .thenReturn(NOW);
            when(messagingEventRepository.saveAndClaim(any()))
                .thenAnswer(invocation -> {
                    MessagingEvent claimedMessagingEvent = invocation.getArgument(0);

                    assertThat(claimedMessagingEvent)
                        .usingRecursiveComparison()
                        .isEqualTo(newMessagingEvent);

                    return false;
                });

            listener.listen(event);

            InOrder inOrder = Mockito.inOrder(dispatcher, messagingEventRepository);
            ArgumentCaptor<MessagingEvent> messagingEventArgumentCaptor = ArgumentCaptor.forClass(MessagingEvent.class);

            inOrder.verify(messagingEventRepository, times(1))
                .findByIdAndLock(event.getIdempotencyKey());
            inOrder.verify(messagingEventRepository, times(1))
                .saveAndClaim(messagingEventArgumentCaptor.capture());

            assertThat(messagingEventArgumentCaptor.getValue())
                .usingRecursiveComparison()
                .isEqualTo(newMessagingEvent);

            verifyNoInteractions(dispatcher);
            verify(messagingEventRepository, never())
                .save(refEq(newMessagingEvent));
        }

        @Test
        @DisplayName("Should update messaging event status to FAILED and wrap exception when dispatcher fails")
        void shouldUpdateMessagingEventStatusToFailedAndWrapExceptionWhenDispatcherFails ()
        {
            AccountRegisteredEvent event = createAccountRegisteredEvent();
            MessagingEvent newMessagingEvent = createMessagingEvent(
                event.getIdempotencyKey(),
                MessagingEventStatus.PROCESSING
            );
            MessagingEvent messagingEventAfterFailure = createMessagingEvent(
                event.getIdempotencyKey(),
                MessagingEventStatus.FAILED
            );

            when(messagingEventRepository.findByIdAndLock(event.getIdempotencyKey()))
                .thenReturn(Optional.empty());
            when(appClock.instant())
                .thenReturn(NOW);
            when(messagingEventRepository.saveAndClaim(any()))
                .thenAnswer(invocation -> {
                    MessagingEvent claimedMessagingEvent = invocation.getArgument(0);

                    assertThat(claimedMessagingEvent)
                        .usingRecursiveComparison()
                        .isEqualTo(newMessagingEvent);

                    return true;
                });
            doThrow(IllegalArgumentException.class)
                .when(dispatcher)
                .dispatch(event);

            MessagingEventProcessingException exception = assertThrows(
                MessagingEventProcessingException.class,
                () -> listener.listen(event)
            );

            InOrder inOrder = Mockito.inOrder(dispatcher, messagingEventRepository);

            inOrder.verify(messagingEventRepository, times(1))
                .findByIdAndLock(event.getIdempotencyKey());
            inOrder.verify(messagingEventRepository, times(1))
                .saveAndClaim(any(MessagingEvent.class));

            inOrder.verify(dispatcher, times(1))
                .dispatch(event);
            inOrder.verify(messagingEventRepository, times(1))
                .save(refEq(messagingEventAfterFailure));
            assertEquals(IllegalArgumentException.class, exception.getCause().getClass());
        }

        @Test
        @DisplayName("Should update messaging event status to PROCESSING and dispatch event")
        void shouldUpdateMessagingEventStatusToProcessingAndDispatchEvent ()
        {
            AccountRegisteredEvent event = createAccountRegisteredEvent();
            MessagingEvent newMessagingEvent = createMessagingEvent(
                event.getIdempotencyKey(),
                MessagingEventStatus.PROCESSING
            );
            MessagingEvent processedMessagingEvent = createMessagingEvent(
                event.getIdempotencyKey(),
                MessagingEventStatus.PROCESSED
            );

            when(messagingEventRepository.findByIdAndLock(event.getIdempotencyKey()))
                .thenReturn(Optional.empty());
            when(appClock.instant())
                .thenReturn(NOW);
            when(messagingEventRepository.saveAndClaim(any()))
                .thenAnswer(invocation -> {
                    MessagingEvent claimedMessagingEvent = invocation.getArgument(0);

                    assertThat(claimedMessagingEvent)
                        .usingRecursiveComparison()
                        .isEqualTo(newMessagingEvent);

                    return true;
                });

            listener.listen(event);

            InOrder inOrder = Mockito.inOrder(dispatcher, messagingEventRepository);

            inOrder.verify(messagingEventRepository, times(1))
                .findByIdAndLock(event.getIdempotencyKey());
            inOrder.verify(messagingEventRepository, times(1))
                .saveAndClaim(any(MessagingEvent.class));

            inOrder.verify(dispatcher, times(1))
                .dispatch(event);
            inOrder.verify(messagingEventRepository, times(1))
                .save(refEq(processedMessagingEvent));
        }
    }
}
