package online.springshop.api.modules.messaging.interfaces.event.dispatcher;

import online.springshop.api.modules.messaging.interfaces.event.handler.AccountEventHandler;
import online.springshop.api.shared.event.account.AccountEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public final class AccountOperationEventDispatcher
{
    private final Map<Class<? extends AccountEvent>, AccountEventHandler<?>> handlers;

    @Autowired
    public AccountOperationEventDispatcher (
        List<AccountEventHandler<?>> handlers
    )
    {
        Objects.requireNonNull(handlers, "handlers must not be null");

        Map<Class<? extends AccountEvent>, AccountEventHandler<?>> handlersByType = new HashMap<>();

        for (AccountEventHandler<?> handler : handlers)
        {
            Objects.requireNonNull(handler, "handler must not be null");

            Class<? extends AccountEvent> eventType = Objects.requireNonNull(
                handler.eventType(),
                "handler type must not be null"
            );

            AccountEventHandler<?> existingHandler = handlersByType.putIfAbsent(eventType, handler);

            if (existingHandler != null)
                throw new IllegalStateException(
                    "Multiple event handlers registered for %s: %s and %s".formatted(
                        eventType.getName(),
                        existingHandler.getClass().getName(),
                        handler.getClass().getName()
                    )
                );
        }

        this.handlers = Map.copyOf(handlersByType);
    }

    public void dispatch (AccountEvent event)
    {
        Objects.requireNonNull(event, "event must not be null");

        AccountEventHandler<?> handler = handlers.get(event.getClass());

        if (handler == null)
            throw new IllegalArgumentException("No event handler registered for %s".formatted(event.getClass().getName()));

        handler.handle(event);
    }
}
