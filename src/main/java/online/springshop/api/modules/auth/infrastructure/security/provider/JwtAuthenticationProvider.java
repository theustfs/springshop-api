package online.springshop.api.modules.auth.infrastructure.security.provider;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.auth.infrastructure.security.jwt.JwtAuthenticationToken;
import online.springshop.api.modules.auth.infrastructure.security.jwt.JwtService;
import online.springshop.api.modules.auth.infrastructure.security.model.UserCredentials;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationProvider implements AuthenticationProvider
{
    private final JwtService jwtService;

    @Override
    public Authentication authenticate (Authentication authentication) throws AuthenticationException
    {
        JwtAuthenticationToken token = (JwtAuthenticationToken) authentication;
        UserCredentials principal = jwtService.extractUserCredentials(token.getAccessToken());

        return new JwtAuthenticationToken(token.getAccessToken(), principal);
    }

    @Override
    public boolean supports (Class<?> authentication)
    {
        return JwtAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
