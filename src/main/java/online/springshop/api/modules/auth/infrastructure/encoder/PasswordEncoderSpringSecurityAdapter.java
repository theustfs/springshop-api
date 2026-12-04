package online.springshop.api.modules.auth.infrastructure.encoder;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.auth.application.port.PasswordEncoder;
import online.springshop.api.modules.auth.domain.account.valueobject.EncodedPassword;
import online.springshop.api.modules.auth.domain.account.valueobject.Password;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PasswordEncoderSpringSecurityAdapter implements PasswordEncoder
{
    private final org.springframework.security.crypto.password.PasswordEncoder encoder;

    @Override
    public EncodedPassword encode (Password password)
    {
        return EncodedPassword.from(encoder.encode(password.getValue()));
    }

    @Override
    public boolean matches (Password raw, EncodedPassword encoded)
    {
        return encoder.matches(raw.getValue(), encoded.getValue());
    }
}
