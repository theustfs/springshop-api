package online.springshop.api.testsupport;

import online.springshop.api.modules.auth.infrastructure.security.configuration.SpringSecurityConfiguration;
import online.springshop.api.modules.auth.infrastructure.security.converter.BearerToAccessTokenConverter;
import online.springshop.api.modules.auth.infrastructure.security.filter.JwtAuthenticationFilter;
import online.springshop.api.modules.auth.infrastructure.security.handler.AccessDeniedHandlerImpl;
import online.springshop.api.modules.auth.infrastructure.security.handler.AuthenticationEntryPointImpl;
import online.springshop.api.modules.auth.infrastructure.security.jwt.JwtService;
import online.springshop.api.modules.auth.infrastructure.security.provider.JwtAuthenticationProvider;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@Import({
    SpringSecurityConfiguration.class,
    BearerToAccessTokenConverter.class,
    JwtAuthenticationFilter.class,
    JwtAuthenticationProvider.class,
    AuthenticationEntryPointImpl.class,
    AccessDeniedHandlerImpl.class
})
public abstract class AbstractSecurityTest
{
    @MockitoBean
    private JwtService jwtService;
}
