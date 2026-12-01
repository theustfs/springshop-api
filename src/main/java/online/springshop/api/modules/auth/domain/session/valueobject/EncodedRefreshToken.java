package online.springshop.api.modules.auth.domain.session.valueobject;

import lombok.Getter;

/** Holds the encoded refresh-token representation intended for persistence and comparison. */
@Getter
public class EncodedRefreshToken
{
    private final String value;

    private EncodedRefreshToken (String value)
    {
        if (value == null)
            throw new NullPointerException("Encoded refresh token value must not be null");

        if (value.isBlank())
            throw new IllegalArgumentException("Encoded refresh token value must not be blank");

        this.value = value;
    }

    public static EncodedRefreshToken from (String value)
    {
        return new EncodedRefreshToken(value);
    }

    @Override
    public boolean equals (Object object)
    {
        if (this == object)
            return true;

        if (!(object instanceof EncodedRefreshToken that))
            return false;

        return value.equals(that.value);
    }

    @Override
    public int hashCode ()
    {
        return value.hashCode();
    }
}
