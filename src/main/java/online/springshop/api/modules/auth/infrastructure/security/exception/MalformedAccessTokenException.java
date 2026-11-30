package online.springshop.api.modules.auth.infrastructure.security.exception;

import org.springframework.security.core.AuthenticationException;

public final class MalformedAccessTokenException extends AuthenticationException implements AccessTokenException
{
    public MalformedAccessTokenException (String message)
    {
        super(message);
    }
}
