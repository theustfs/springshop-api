package online.springshop.api.modules.messaging.interfaces.event.handler;

import com.fasterxml.uuid.Generators;
import online.springshop.api.modules.messaging.application.usecase.SendAccountDeletionConfirmationMailUseCase;
import online.springshop.api.shared.event.account.AccountDeletionEvent;
import online.springshop.api.shared.idempotency.IdempotencyKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Account deletion event handler tests")
class AccountDeletionEventHandlerTest
{
    @Mock
    private SendAccountDeletionConfirmationMailUseCase useCase;

    @InjectMocks
    private AccountDeletionEventHandler handler;

    @Test
    @DisplayName("Should support account registered event")
    void shouldSupportAccountRegisteredEvent ()
    {
        assertEquals(AccountDeletionEvent.class, handler.eventType());
    }

    @Test
    @DisplayName("Should send account deletion confirmation mail")
    void shouldSendAccountDeletionConfirmationMail ()
    {
        AccountDeletionEvent event = new AccountDeletionEvent(
            new IdempotencyKey(Generators.timeBasedEpochGenerator().generate()),
            "test@example.com",
            "000000",
            Duration.ofMinutes(1),
            Instant.now()
        );

        handler.handle(event);

        verify(useCase, times(1)).sendMail(event);
    }
}