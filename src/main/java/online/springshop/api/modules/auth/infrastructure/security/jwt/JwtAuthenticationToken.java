package online.springshop.api.modules.auth.infrastructure.security.jwt;

import lombok.Getter;
import online.springshop.api.modules.auth.infrastructure.security.model.AccessToken;
import online.springshop.api.modules.auth.infrastructure.security.model.UserCredentials;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

@Getter
public class JwtAuthenticationToken extends AbstractAuthenticationToken
{
    private final AccessToken accessToken;
    private final UserCredentials principal;

    public JwtAuthenticationToken (
        AccessToken accessToken
    )
    {
        super(null);

        this.principal = null;
        this.accessToken = accessToken;
    }

    public JwtAuthenticationToken (
        AccessToken accessToken,
        UserCredentials principal
    )
    {
        super(List.of(
            new SimpleGrantedAuthority(principal.role().getAuthority())
        ));

        this.principal = principal;
        this.accessToken = accessToken;

        super.setAuthenticated(true);
    }

    @Override
    public UserCredentials getPrincipal ()
    {
        return principal;
    }

    @Override
    public Object getCredentials ()
    {
        return accessToken;
    }
}
