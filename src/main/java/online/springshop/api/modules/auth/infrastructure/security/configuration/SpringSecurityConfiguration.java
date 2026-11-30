package online.springshop.api.modules.auth.infrastructure.security.configuration;

import online.springshop.api.modules.auth.infrastructure.security.filter.JwtAuthenticationFilter;
import online.springshop.api.modules.auth.infrastructure.security.handler.AccessDeniedHandlerImpl;
import online.springshop.api.modules.auth.infrastructure.security.handler.AuthenticationEntryPointImpl;
import online.springshop.api.modules.auth.infrastructure.security.provider.JwtAuthenticationProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SpringSecurityConfiguration
{
    @Bean
    SecurityFilterChain securityFilterChain (
        HttpSecurity httpSecurity,
        AuthenticationEntryPointImpl authenticationEntryPointImpl,
        AccessDeniedHandlerImpl accessDeniedHandlerImpl,
        JwtAuthenticationFilter jwtAuthenticationFilter
    ) throws Exception
    {
        return httpSecurity
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(smc -> smc
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/actuator/**",
                    "/docs/**",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/webhooks/**"
                ).permitAll()
                .anyRequest().denyAll()
            )
            .exceptionHandling(ehc -> ehc
                .authenticationEntryPoint(authenticationEntryPointImpl)
                .accessDeniedHandler(accessDeniedHandlerImpl)
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    @Bean
    AuthenticationManager authenticationManager (JwtAuthenticationProvider provider)
    {
        return new ProviderManager(provider);
    }
}
