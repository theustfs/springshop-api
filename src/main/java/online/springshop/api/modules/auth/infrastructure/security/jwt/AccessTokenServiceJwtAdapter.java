package online.springshop.api.modules.auth.infrastructure.security.jwt;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.auth.application.model.AccessToken;
import online.springshop.api.modules.auth.application.model.UserCredentials;
import online.springshop.api.modules.auth.application.port.AccessTokenService;
import online.springshop.api.modules.auth.domain.account.Role;
import online.springshop.api.modules.auth.domain.account.valueobject.Email;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AccessTokenServiceJwtAdapter implements AccessTokenService
{
    private final JwtService jwtService;

    @Override
    public AccessToken issue (UUID accountId, Email email, Role role)
    {
        return jwtService.generateAccessToken(accountId, email, role);
    }

    @Override
    public UserCredentials extract (AccessToken accessToken)
    {
        return jwtService.extractUserCredentials(accessToken);
    }
}
