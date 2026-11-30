package online.springshop.api.modules.auth.infrastructure.security.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.auth.infrastructure.security.converter.BearerToAccessTokenConverter;
import online.springshop.api.modules.auth.infrastructure.security.handler.AuthenticationEntryPointImpl;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter
{
    private final BearerToAccessTokenConverter converter;
    private final AuthenticationManager authenticationManager;
    private final AuthenticationEntryPointImpl authenticationEntryPointImpl;

    @Override
    protected void doFilterInternal (
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain
    ) throws ServletException, IOException
    {
        Authentication authentication = converter.convert(request);

        if (authentication == null)
        {
            filterChain.doFilter(request, response);

            return;
        }

        try
        {
            Authentication authenticated = authenticationManager.authenticate(authentication);
            SecurityContextHolder.getContext().setAuthentication(authenticated);
            filterChain.doFilter(request, response);
        }
        catch (AuthenticationException ex)
        {
            SecurityContextHolder.clearContext();
            authenticationEntryPointImpl.commence(request, response, ex);
        }
    }
}
