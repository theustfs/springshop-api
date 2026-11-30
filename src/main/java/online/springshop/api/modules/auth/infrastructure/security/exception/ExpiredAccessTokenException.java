package online.springshop.api.modules.auth.infrastructure.security.exception;

import org.springframework.security.core.AuthenticationException;

public final class ExpiredAccessTokenException extends AuthenticationException implements AccessTokenException
{
    public ExpiredAccessTokenException (String message)
    {
        super(message);
    }
}
