package online.springshop.api.modules.auth.infrastructure.security.model;

import online.springshop.api.modules.auth.infrastructure.security.exception.InvalidAccessTokenException;

/** Immutable wrapper for a serialized access token. */
public record AccessToken (
    String value
)
{
    /**
     * Creates an access token wrapper.
     *
     * @param value non-null, non-blank serialized token
     * @throws InvalidAccessTokenException if {@code value} is null or blank
     */
    public AccessToken
    {
        if (value == null)
            throw new InvalidAccessTokenException("Access token value must not be null");

        if (value.isBlank())
            throw new InvalidAccessTokenException("Access token value must not be blank");
    }
}
