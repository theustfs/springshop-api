package online.springshop.api.modules.auth.domain.session.valueobject;

import lombok.Getter;
import online.springshop.api.modules.auth.domain.session.exception.InvalidRefreshTokenException;
import online.springshop.api.modules.auth.domain.session.policy.RefreshTokenPolicy;

import java.util.Objects;

/** A raw refresh token validated against the session domain's token constraints. */
@Getter
public final class RefreshToken
{
    private final String value;

    private RefreshToken (String value)
    {
        this.value = Objects.requireNonNull(value);
    }

    /**
     * Creates a refresh token from untrusted input, reporting invalid values as a domain exception.
     * @param value refresh token value
     * @return validated refresh token
     * @throws InvalidRefreshTokenException if the value is {@code null}, blank, or has the wrong length
     */
    public static RefreshToken of (String value)
    {
        if (value == null)
            throw new InvalidRefreshTokenException("Refresh token value must not be null");

        if (value.isBlank())
            throw new InvalidRefreshTokenException("Refresh token value must not be blank");

        if (value.length() != RefreshTokenPolicy.LENGTH)
            throw new InvalidRefreshTokenException(
                "Refresh token value must contain exactly %s character".formatted(RefreshTokenPolicy.LENGTH)
            );

        return new RefreshToken(value);
    }

    /**
     * Creates a refresh token from trusted input, while still enforcing its basic representation constraints.
     * @param value refresh token value
     * @return validated refresh token
     * @throws NullPointerException if the value is {@code null}
     * @throws IllegalArgumentException if the value is blank or has the wrong length
     */
    public static RefreshToken from (String value)
    {
        if (value == null)
            throw new NullPointerException("Refresh token value must not be null");

        if (value.isBlank())
            throw new IllegalArgumentException("Refresh token value must not be blank");

        if (value.length() != RefreshTokenPolicy.LENGTH)
            throw new IllegalArgumentException(
                "Refresh token value must contain exactly %s character".formatted(RefreshTokenPolicy.LENGTH)
            );

        return new RefreshToken(value);
    }

    @Override
    public boolean equals (Object object)
    {
        if (this == object)
            return true;

        if (!(object instanceof RefreshToken that))
            return false;

        return value.equals(that.value);
    }

    @Override
    public int hashCode ()
    {
        return value.hashCode();
    }
}
