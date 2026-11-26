package online.springshop.api.modules.messaging.interfaces.event.handler;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.messaging.application.usecase.SendAccountEmailUpdateStepTwoConfirmationMailUseCase;
import online.springshop.api.shared.event.account.AccountEvent;
import online.springshop.api.shared.event.account.AccountEmailUpdateStepTwoEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class AccountEmailUpdateStepTwoEventHandler implements AccountEventHandler<AccountEmailUpdateStepTwoEvent>
{
    private final SendAccountEmailUpdateStepTwoConfirmationMailUseCase useCase;

    @Override
    public Class<AccountEmailUpdateStepTwoEvent> eventType ()
    {
        return AccountEmailUpdateStepTwoEvent.class;
    }

    @Override
    public void handle (AccountEvent event)
    {
        useCase.sendMail((AccountEmailUpdateStepTwoEvent) event);
    }
}
