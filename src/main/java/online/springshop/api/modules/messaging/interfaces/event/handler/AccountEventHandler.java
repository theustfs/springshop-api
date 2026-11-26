package online.springshop.api.modules.messaging.interfaces.event.handler;

import online.springshop.api.shared.event.account.AccountEvent;

public interface AccountEventHandler <T extends AccountEvent>
{
    Class<T> eventType ();

    void handle (AccountEvent event);
}
