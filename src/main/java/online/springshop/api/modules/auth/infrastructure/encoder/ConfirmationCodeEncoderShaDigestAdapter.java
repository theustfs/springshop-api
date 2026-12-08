package online.springshop.api.modules.auth.infrastructure.encoder;

import online.springshop.api.modules.auth.application.port.ConfirmationCodeEncoder;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ConfirmationCode;
import online.springshop.api.modules.auth.domain.useraction.valueobject.EncodedConfirmationCode;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@Component
public class ConfirmationCodeEncoderShaDigestAdapter implements ConfirmationCodeEncoder
{
    @Override
    public EncodedConfirmationCode encode (ConfirmationCode confirmationCode)
    {
        try
        {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(confirmationCode.getValue().getBytes(StandardCharsets.UTF_8));

            return EncodedConfirmationCode.from(Base64.getUrlEncoder().encodeToString(hash));
        }
        catch (NoSuchAlgorithmException ex)
        {
            throw new RuntimeException(ex);
        }
    }

    @Override
    public boolean matches (ConfirmationCode raw, EncodedConfirmationCode encoded)
    {
        return MessageDigest.isEqual(
            encode(raw).getValue().getBytes(StandardCharsets.UTF_8),
            encoded.getValue().getBytes(StandardCharsets.UTF_8)
        );
    }
}
