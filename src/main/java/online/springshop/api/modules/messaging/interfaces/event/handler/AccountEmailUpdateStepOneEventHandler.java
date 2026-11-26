package online.springshop.api.modules.messaging.interfaces.event.handler;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.messaging.application.usecase.SendAccountEmailUpdateStepOneConfirmationMailUseCase;
import online.springshop.api.shared.event.account.AccountEvent;
import online.springshop.api.shared.event.account.AccountEmailUpdateStepOneEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class AccountEmailUpdateStepOneEventHandler implements AccountEventHandler<AccountEmailUpdateStepOneEvent>
{
    private final SendAccountEmailUpdateStepOneConfirmationMailUseCase useCase;

    @Override
    public Class<AccountEmailUpdateStepOneEvent> eventType ()
    {
        return AccountEmailUpdateStepOneEvent.class;
    }

    @Override
    public void handle (AccountEvent event)
    {
        useCase.sendMail((AccountEmailUpdateStepOneEvent) event);
    }
}
