package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.account.Role;
import online.springshop.api.modules.auth.domain.account.valueobject.Email;
import online.springshop.api.modules.auth.application.model.AccessToken;
import online.springshop.api.modules.auth.application.model.UserCredentials;

import java.util.UUID;

public interface AccessTokenService
{
    /**
     * Generates an access token
     * @return new {@code AccessToken}
     */
    AccessToken issue (UUID accountId, Email email, Role role);

    /**
     * Extract user credentials information from the access token
     * @param accessToken access token that the user credentials will be extracted from
     * @return {@code UserCredentials}
     */
    UserCredentials extract (AccessToken accessToken);
}
