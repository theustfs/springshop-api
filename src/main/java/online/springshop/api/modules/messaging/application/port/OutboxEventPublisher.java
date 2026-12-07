package online.springshop.api.modules.messaging.application.port;

import com.fasterxml.jackson.core.JsonProcessingException;
import online.springshop.api.modules.messaging.application.model.OutboxEvent;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

public interface OutboxEventPublisher
{
    /**
     * Publishes an event to the messaging infrastructure.
     * @param event event to be published
     */
    void publish (OutboxEvent event) throws JsonProcessingException, ExecutionException, InterruptedException, TimeoutException;
}
