package online.springshop.api.modules.messaging.interfaces.event.handler;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.messaging.application.usecase.SendAccountDeletionConfirmationMailUseCase;
import online.springshop.api.shared.event.account.AccountEvent;
import online.springshop.api.shared.event.account.AccountDeletionEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class AccountDeletionEventHandler implements AccountEventHandler<AccountDeletionEvent>
{
    private final SendAccountDeletionConfirmationMailUseCase useCase;

    @Override
    public Class<AccountDeletionEvent> eventType ()
    {
        return AccountDeletionEvent.class;
    }

    @Override
    public void handle (AccountEvent event)
    {
        useCase.sendMail((AccountDeletionEvent) event);
    }
}
