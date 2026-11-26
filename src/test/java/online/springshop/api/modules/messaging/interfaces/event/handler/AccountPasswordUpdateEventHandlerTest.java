package online.springshop.api.modules.messaging.interfaces.event.handler;

import com.fasterxml.uuid.Generators;
import online.springshop.api.modules.messaging.application.usecase.SendAccountPasswordUpdateConfirmationMailUseCase;
import online.springshop.api.shared.event.account.AccountPasswordUpdateEvent;
import online.springshop.api.shared.idempotency.IdempotencyKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Account password update event handler tests")
class AccountPasswordUpdateEventHandlerTest
{
    @Mock
    private SendAccountPasswordUpdateConfirmationMailUseCase useCase;

    @InjectMocks
    private AccountPasswordUpdateEventHandler handler;

    @Test
    @DisplayName("Should support account password update event")
    void shouldSupportAccountRegisteredEvent ()
    {
        assertEquals(AccountPasswordUpdateEvent.class, handler.eventType());
    }

    @Test
    @DisplayName("Should send account password update confirmation mail")
    void shouldSendAccountPasswordUpdateConfirmationMail ()
    {
        AccountPasswordUpdateEvent event = new AccountPasswordUpdateEvent(
            new IdempotencyKey(Generators.timeBasedEpochGenerator().generate()),
            "test@example.com",
            "000000",
            Duration.ofMinutes(1)
        );

        handler.handle(event);

        verify(useCase, times(1)).sendMail(event);
    }
}