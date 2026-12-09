package online.springshop.api.modules.auth.application.exception;

public final class EmailAlreadyRegisteredException extends RuntimeException
{
    public EmailAlreadyRegisteredException (String message)
    {
        super(message);
    }
}
