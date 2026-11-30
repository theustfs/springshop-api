package online.springshop.api.modules.auth.infrastructure.security.converter;

import jakarta.servlet.http.HttpServletRequest;
import online.springshop.api.modules.auth.infrastructure.security.jwt.JwtAuthenticationToken;
import online.springshop.api.modules.auth.infrastructure.security.model.AccessToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationConverter;
import org.springframework.stereotype.Component;

@Component
public class BearerToAccessTokenConverter implements AuthenticationConverter
{
    @Override
    public Authentication convert (HttpServletRequest request)
    {
        String header = request.getHeader("Authorization");

        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7))
            return null;

        String token = header.substring(7);

        if (token.isBlank())
            return null;

        AccessToken accessToken = new AccessToken(token);

        return new JwtAuthenticationToken(accessToken);
    }
}
