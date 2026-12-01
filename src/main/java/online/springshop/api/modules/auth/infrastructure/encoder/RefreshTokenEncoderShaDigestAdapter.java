package online.springshop.api.modules.auth.infrastructure.encoder;

import online.springshop.api.modules.auth.application.port.RefreshTokenEncoder;
import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;
import online.springshop.api.modules.auth.domain.session.valueobject.RefreshToken;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@Component
public class RefreshTokenEncoderShaDigestAdapter implements RefreshTokenEncoder
{
    @Override
    public EncodedRefreshToken encode (RefreshToken refreshToken)
    {
        try
        {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(refreshToken.getValue().getBytes(StandardCharsets.UTF_8));

            return EncodedRefreshToken.from(Base64.getUrlEncoder().encodeToString(hash));
        }
        catch (NoSuchAlgorithmException ex)
        {
            throw new RuntimeException(ex);
        }
    }

    @Override
    public boolean matches (RefreshToken raw, EncodedRefreshToken encoded)
    {
        return MessageDigest.isEqual(
            encode(raw).getValue().getBytes(StandardCharsets.UTF_8),
            encoded.getValue().getBytes(StandardCharsets.UTF_8)
        );
    }
}
