package online.springshop.api.modules.auth.application.exception;

public class NoAccountVerificationPendingException extends RuntimeException
{
    public NoAccountVerificationPendingException(String message)
    {
        super(message);
    }
}
