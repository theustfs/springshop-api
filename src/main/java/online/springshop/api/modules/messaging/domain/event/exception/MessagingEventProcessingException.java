package online.springshop.api.modules.messaging.domain.event.exception;

public class MessagingEventProcessingException extends RuntimeException
{
    public MessagingEventProcessingException (String message, Throwable cause)
    {
        super(message, cause);
    }
}
