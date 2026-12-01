package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.session.policy.RefreshTokenPolicy;
import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;
import online.springshop.api.modules.auth.domain.session.valueobject.RefreshToken;
import online.springshop.api.modules.auth.infrastructure.encoder.RefreshTokenEncoderShaDigestAdapter;
import online.springshop.api.testsupport.AbstractSpringUnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

@Import(RefreshTokenEncoderShaDigestAdapter.class)
@DisplayName("Refresh token encoder compliance tests")
class RefreshTokenEncoderComplianceTest extends AbstractSpringUnitTest
{
    @Autowired
    private RefreshTokenEncoder encoder;

    private static final String RAW_TOKEN = "a".repeat(RefreshTokenPolicy.LENGTH);

    @Test
    @DisplayName("Should encode refresh token")
    void shouldEncodeRefreshToken ()
    {
        RefreshToken raw = RefreshToken.from(RAW_TOKEN);

        EncodedRefreshToken encoded = encoder.encode(raw);

        assertNotNull(encoded);
    }

    @Test
    @DisplayName("Same encoded value should match")
    void sameEncodedValueShouldMatch ()
    {
        RefreshToken raw = RefreshToken.from(RAW_TOKEN);
        EncodedRefreshToken encoded = encoder.encode(raw);

        assertTrue(encoder.matches(raw, encoded));
    }

    @Test
    @DisplayName("Different encoded value should not match")
    void differentEncodedValueShouldNotMatch ()
    {
        RefreshToken raw1 = RefreshToken.from(RAW_TOKEN);
        RefreshToken raw2 = RefreshToken.from(RAW_TOKEN.replaceFirst("\\w", "b"));
        EncodedRefreshToken encoded = encoder.encode(raw1);

        assertTrue(encoder.matches(raw1, encoded));
        assertFalse(encoder.matches(raw2, encoded));
    }
}