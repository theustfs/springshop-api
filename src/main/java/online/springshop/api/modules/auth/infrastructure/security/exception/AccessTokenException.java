package online.springshop.api.modules.auth.infrastructure.security.exception;

public sealed interface AccessTokenException
    permits ExpiredAccessTokenException, InvalidAccessTokenException, MalformedAccessTokenException
{

}
