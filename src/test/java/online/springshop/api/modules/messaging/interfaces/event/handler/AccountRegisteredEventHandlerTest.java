package online.springshop.api.modules.messaging.interfaces.event.handler;

import com.fasterxml.uuid.Generators;
import online.springshop.api.modules.messaging.application.usecase.SendAccountRegistrationConfirmationMailUseCase;
import online.springshop.api.shared.event.account.AccountRegisteredEvent;
import online.springshop.api.shared.idempotency.IdempotencyKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Account registered event handler tests")
class AccountRegisteredEventHandlerTest
{
    @Mock
    private SendAccountRegistrationConfirmationMailUseCase useCase;

    @InjectMocks
    private AccountRegisteredEventHandler handler;

    @Test
    @DisplayName("Should support account registered event")
    void shouldSupportAccountRegisteredEvent ()
    {
        assertEquals(AccountRegisteredEvent.class, handler.eventType());
    }

    @Test
    @DisplayName("Should send account registration confirmation mail")
    void shouldSendAccountRegistrationConfirmationMail ()
    {
        AccountRegisteredEvent event = new AccountRegisteredEvent(
            new IdempotencyKey(Generators.timeBasedEpochGenerator().generate()),
            "test@example.com",
            "000000",
            Duration.ofMinutes(1)
        );

        handler.handle(event);

        verify(useCase, times(1)).sendMail(event);
    }
}