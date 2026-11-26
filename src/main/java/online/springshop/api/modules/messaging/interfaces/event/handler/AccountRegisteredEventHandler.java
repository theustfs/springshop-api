package online.springshop.api.modules.messaging.interfaces.event.handler;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.messaging.application.usecase.SendAccountRegistrationConfirmationMailUseCase;
import online.springshop.api.shared.event.account.AccountEvent;
import online.springshop.api.shared.event.account.AccountRegisteredEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class AccountRegisteredEventHandler implements AccountEventHandler<AccountRegisteredEvent>
{
    private final SendAccountRegistrationConfirmationMailUseCase useCase;

    @Override
    public Class<AccountRegisteredEvent> eventType ()
    {
        return AccountRegisteredEvent.class;
    }

    @Override
    public void handle (AccountEvent event)
    {
        useCase.sendMail((AccountRegisteredEvent) event);
    }
}
