package online.springshop.api.modules.auth.domain.session.exception;

/** Signals that an untrusted refresh-token value does not satisfy the token's domain constraints. */
public class InvalidRefreshTokenException extends RuntimeException
{
    /** Creates an exception with a description of the validation failure. */
    public InvalidRefreshTokenException (String message)
    {
        super(message);
    }
}
