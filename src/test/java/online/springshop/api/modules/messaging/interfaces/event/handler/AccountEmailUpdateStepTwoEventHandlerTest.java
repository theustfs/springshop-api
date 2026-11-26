package online.springshop.api.modules.messaging.interfaces.event.handler;

import com.fasterxml.uuid.Generators;
import online.springshop.api.modules.messaging.application.usecase.SendAccountEmailUpdateStepTwoConfirmationMailUseCase;
import online.springshop.api.shared.event.account.AccountEmailUpdateStepTwoEvent;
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
@DisplayName("Account email update step two event handler tests")
class AccountEmailUpdateStepTwoEventHandlerTest
{
    @Mock
    private SendAccountEmailUpdateStepTwoConfirmationMailUseCase useCase;

    @InjectMocks
    private AccountEmailUpdateStepTwoEventHandler handler;

    @Test
    @DisplayName("Should support account email update step two update event")
    void shouldSupportAccountEmailUpdateStepTwoEvent ()
    {
        assertEquals(AccountEmailUpdateStepTwoEvent.class, handler.eventType());
    }

    @Test
    @DisplayName("Should send account email update step two confirmation mail")
    void shouldSendAccountEmailUpdateStepTwoConfirmationMail ()
    {
        AccountEmailUpdateStepTwoEvent event = new AccountEmailUpdateStepTwoEvent(
            new IdempotencyKey(Generators.timeBasedEpochGenerator().generate()),
            "test@example.com",
            "000000",
            Duration.ofMinutes(1)
        );

        handler.handle(event);

        verify(useCase, times(1)).sendMail(event);
    }
}