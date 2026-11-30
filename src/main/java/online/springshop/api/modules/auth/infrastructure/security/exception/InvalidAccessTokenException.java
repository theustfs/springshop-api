package online.springshop.api.modules.auth.infrastructure.security.exception;

import org.springframework.security.core.AuthenticationException;

public final class InvalidAccessTokenException extends AuthenticationException implements AccessTokenException
{
    public InvalidAccessTokenException (String message)
    {
        super(message);
    }
}
