package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.session.valueobject.RefreshToken;

public interface RefreshTokenGenerator
{
    /**
     * generates a new {@link RefreshToken}
     * @return generated {@code RefreshToken}
     */
    RefreshToken generate ();
}
