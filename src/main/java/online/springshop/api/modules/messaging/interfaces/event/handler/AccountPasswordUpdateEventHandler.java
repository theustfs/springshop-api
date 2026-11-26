package online.springshop.api.modules.messaging.interfaces.event.handler;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.messaging.application.usecase.SendAccountPasswordUpdateConfirmationMailUseCase;
import online.springshop.api.shared.event.account.AccountEvent;
import online.springshop.api.shared.event.account.AccountPasswordUpdateEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class AccountPasswordUpdateEventHandler implements AccountEventHandler<AccountPasswordUpdateEvent>
{
    private final SendAccountPasswordUpdateConfirmationMailUseCase useCase;

    @Override
    public Class<AccountPasswordUpdateEvent> eventType ()
    {
        return AccountPasswordUpdateEvent.class;
    }

    @Override
    public void handle (AccountEvent event)
    {
        useCase.sendMail((AccountPasswordUpdateEvent) event);
    }
}
