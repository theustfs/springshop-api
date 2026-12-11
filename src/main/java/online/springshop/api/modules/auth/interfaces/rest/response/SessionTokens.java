package online.springshop.api.modules.auth.interfaces.rest.response;

import online.springshop.api.modules.auth.application.model.AccessToken;
import online.springshop.api.modules.auth.domain.session.valueobject.RefreshToken;

public record SessionTokens (
    AccessToken accessToken,
    RefreshToken refreshToken
)
{

}
