package online.springshop.api.modules.messaging.interfaces.event.dispatcher;

import com.fasterxml.uuid.Generators;
import online.springshop.api.modules.messaging.interfaces.event.handler.*;
import online.springshop.api.shared.event.account.*;
import online.springshop.api.shared.idempotency.IdempotencyKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Account operation event dispatcher tests")
class AccountOperationEventDispatcherTest
{
    @Mock
    private AccountRegisteredEventHandler accountRegisteredEventHandler;

    @Mock
    private AccountPasswordUpdateEventHandler accountPasswordUpdateEventHandler;

    @Mock
    private AccountEmailUpdateStepOneEventHandler accountEmailUpdateStepOneEventHandler;

    @Mock
    private AccountEmailUpdateStepTwoEventHandler accountEmailUpdateStepTwoEventHandler;

    @Mock
    private AccountDeletionEventHandler accountDeletionEventHandler;

    private AccountOperationEventDispatcher dispatcher;

    @BeforeEach
    public void setup ()
    {
        when(accountRegisteredEventHandler.eventType()).thenReturn(AccountRegisteredEvent.class);
        when(accountPasswordUpdateEventHandler.eventType()).thenReturn(AccountPasswordUpdateEvent.class);
        when(accountEmailUpdateStepOneEventHandler.eventType()).thenReturn(AccountEmailUpdateStepOneEvent.class);
        when(accountEmailUpdateStepTwoEventHandler.eventType()).thenReturn(AccountEmailUpdateStepTwoEvent.class);
        when(accountDeletionEventHandler.eventType()).thenReturn(AccountDeletionEvent.class);

        dispatcher = new AccountOperationEventDispatcher(
            List.of(
                accountRegisteredEventHandler,
                accountPasswordUpdateEventHandler,
                accountEmailUpdateStepOneEventHandler,
                accountEmailUpdateStepTwoEventHandler,
                accountDeletionEventHandler
            )
        );
    }

    @Test
    @DisplayName("Should dispatch account registered events")
    void shouldDispatchAccountRegisteredEvents ()
    {
        AccountRegisteredEvent event = new AccountRegisteredEvent(
            new IdempotencyKey(Generators.timeBasedEpochGenerator().generate()),
            "test@example.com",
            "000000",
            Duration.ofMinutes(1)
        );

        dispatcher.dispatch(event);

        verify(accountRegisteredEventHandler, times(1)).handle(event);
        verify(accountPasswordUpdateEventHandler, never()).handle(event);
        verify(accountEmailUpdateStepOneEventHandler, never()).handle(event);
        verify(accountEmailUpdateStepTwoEventHandler, never()).handle(event);
        verify(accountDeletionEventHandler, never()).handle(event);
    }

    @Test
    @DisplayName("Should dispatch account password update events")
    void shouldDispatchAccountPasswordUpdateEvents ()
    {
        AccountPasswordUpdateEvent event = new AccountPasswordUpdateEvent(
            new IdempotencyKey(Generators.timeBasedEpochGenerator().generate()),
            "test@example.com",
            "000000",
            Duration.ofMinutes(1)
        );

        dispatcher.dispatch(event);

        verify(accountPasswordUpdateEventHandler, times(1)).handle(event);
        verify(accountRegisteredEventHandler, never()).handle(event);
        verify(accountEmailUpdateStepOneEventHandler, never()).handle(event);
        verify(accountEmailUpdateStepTwoEventHandler, never()).handle(event);
        verify(accountDeletionEventHandler, never()).handle(event);
    }

    @Test
    @DisplayName("Should dispatch account email update step one events")
    void shouldDispatchAccountEmailUpdateStepOneEvents ()
    {
        AccountEmailUpdateStepOneEvent event = new AccountEmailUpdateStepOneEvent(
            new IdempotencyKey(Generators.timeBasedEpochGenerator().generate()),
            "test@example.com",
            "000000",
            Duration.ofMinutes(1)
        );

        dispatcher.dispatch(event);

        verify(accountEmailUpdateStepOneEventHandler, times(1)).handle(event);
        verify(accountRegisteredEventHandler, never()).handle(event);
        verify(accountPasswordUpdateEventHandler, never()).handle(event);
        verify(accountEmailUpdateStepTwoEventHandler, never()).handle(event);
        verify(accountDeletionEventHandler, never()).handle(event);
    }

    @Test
    @DisplayName("Should dispatch account email update step two events")
    void shouldDispatchAccountEmailUpdateStepTwoEvents ()
    {
        AccountEmailUpdateStepTwoEvent event = new AccountEmailUpdateStepTwoEvent(
            new IdempotencyKey(Generators.timeBasedEpochGenerator().generate()),
            "test@example.com",
            "000000",
            Duration.ofMinutes(1)
        );

        dispatcher.dispatch(event);

        verify(accountEmailUpdateStepTwoEventHandler, times(1)).handle(event);
        verify(accountRegisteredEventHandler, never()).handle(event);
        verify(accountPasswordUpdateEventHandler, never()).handle(event);
        verify(accountEmailUpdateStepOneEventHandler, never()).handle(event);
        verify(accountDeletionEventHandler, never()).handle(event);
    }

    @Test
    @DisplayName("Should dispatch account deletion events")
    void shouldDispatchAccountDeletionEvents ()
    {
        AccountDeletionEvent event = new AccountDeletionEvent(
            new IdempotencyKey(Generators.timeBasedEpochGenerator().generate()),
            "test@example.com",
            "000000",
            Duration.ofMinutes(1),
            Instant.now()
        );

        dispatcher.dispatch(event);

        verify(accountDeletionEventHandler, times(1)).handle(event);
        verify(accountRegisteredEventHandler, never()).handle(event);
        verify(accountPasswordUpdateEventHandler, never()).handle(event);
        verify(accountEmailUpdateStepOneEventHandler, never()).handle(event);
        verify(accountEmailUpdateStepTwoEventHandler, never()).handle(event);
    }
}
