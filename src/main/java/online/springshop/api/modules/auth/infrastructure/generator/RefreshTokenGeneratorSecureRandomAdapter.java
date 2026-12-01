package online.springshop.api.modules.auth.infrastructure.generator;

import online.springshop.api.modules.auth.application.port.RefreshTokenGenerator;
import online.springshop.api.modules.auth.domain.session.policy.RefreshTokenPolicy;
import online.springshop.api.modules.auth.domain.session.valueobject.RefreshToken;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class RefreshTokenGeneratorSecureRandomAdapter implements RefreshTokenGenerator
{
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String CHARACTERS =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    @Override
    public RefreshToken generate ()
    {
        StringBuilder sb = new StringBuilder(32);

        for  (int i = 0; i < RefreshTokenPolicy.LENGTH; i++)
            sb.append(CHARACTERS.charAt(SECURE_RANDOM.nextInt(CHARACTERS.length())));

        return RefreshToken.from(sb.toString());
    }
}
