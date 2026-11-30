package online.springshop.api.modules.auth.infrastructure.security.model;

import online.springshop.api.modules.auth.domain.account.Role;
import online.springshop.api.modules.auth.domain.account.valueobject.Email;

import java.util.UUID;

/**
 * Identity and authority data extracted from a verified access token.
 *
 * <p>This record represents the Spring Boot authentication principal: it carries the account
 * identifier, email, and role associated with the authenticated request.</p>
 *
 * @param id authenticated account UUID
 * @param email authenticated account email
 * @param role authenticated account role
 */
public record UserCredentials (
    UUID id,
    Email email,
    Role role
)
{

}
