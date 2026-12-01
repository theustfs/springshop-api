package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;
import online.springshop.api.modules.auth.domain.session.valueobject.RefreshToken;

public interface RefreshTokenEncoder
{
    /**
     * encodes a refresh token
     * @param refreshToken refresh token to be encoded
     * @return the {@code EncodedRefreshToken}
     */
    EncodedRefreshToken encode (RefreshToken refreshToken);

    /**
     * matches the raw refresh token with the encoded refresh token
     * @param raw the raw refresh token
     * @param encoded the encoded refresh token
     * @return {@code true} if the encoded refresh token was generated from the raw refresh token, false otherwise
     */
    boolean matches (RefreshToken raw, EncodedRefreshToken encoded);
}
