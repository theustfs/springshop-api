package online.springshop.api.modules.auth.infrastructure.security.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class PasswordEncoderConfiguration
{
    @Bean
    PasswordEncoder passwordEncoder ()
    {
        Map<String, PasswordEncoder> encoders = new HashMap<>();

        Argon2PasswordEncoder argon2PasswordEncoder = new Argon2PasswordEncoder(
            16,
            32,
            2,
            2<<14,
            2
        );

        encoders.put("argon2", argon2PasswordEncoder);

        DelegatingPasswordEncoder delegatingPasswordEncoder = new DelegatingPasswordEncoder("argon2", encoders);
        delegatingPasswordEncoder.setDefaultPasswordEncoderForMatches(argon2PasswordEncoder);

        return delegatingPasswordEncoder;
    }
}
