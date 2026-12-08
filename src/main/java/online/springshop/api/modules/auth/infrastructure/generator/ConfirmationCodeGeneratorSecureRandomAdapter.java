package online.springshop.api.modules.auth.infrastructure.generator;

import online.springshop.api.modules.auth.application.port.ConfirmationCodeGenerator;
import online.springshop.api.modules.auth.domain.useraction.policy.ConfirmationCodePolicy;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ConfirmationCode;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class ConfirmationCodeGeneratorSecureRandomAdapter implements ConfirmationCodeGenerator
{
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String CHARACTERS = "0123456789";

    @Override
    public ConfirmationCode generate ()
    {
        StringBuilder sb = new StringBuilder(ConfirmationCodePolicy.LENGTH);

        for  (int i = 0; i < ConfirmationCodePolicy.LENGTH; i++)
            sb.append(CHARACTERS.charAt(SECURE_RANDOM.nextInt(CHARACTERS.length())));

        return ConfirmationCode.from(sb.toString());
    }
}
