package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.useraction.policy.ConfirmationCodePolicy;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ConfirmationCode;
import online.springshop.api.modules.auth.domain.useraction.valueobject.EncodedConfirmationCode;
import online.springshop.api.modules.auth.infrastructure.encoder.ConfirmationCodeEncoderShaDigestAdapter;
import online.springshop.api.testsupport.AbstractSpringUnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

@Import(ConfirmationCodeEncoderShaDigestAdapter.class)
@DisplayName("Confirmation code encoder compliance tests")
class ConfirmationCodeEncoderComplianceTest extends AbstractSpringUnitTest
{
    @Autowired
    private ConfirmationCodeEncoder encoder;

    @Test
    @DisplayName("Should encode confirmation code")
    void shouldEncodeConfirmationCode ()
    {
        ConfirmationCode confirmationCode = ConfirmationCode.from("0".repeat(ConfirmationCodePolicy.LENGTH));

        EncodedConfirmationCode encodedConfirmationCode = encoder.encode(confirmationCode);

        assertNotNull(encodedConfirmationCode);
        assertNotEquals(confirmationCode.getValue(), encodedConfirmationCode.getValue());
    }

    @Test
    @DisplayName("Encoded value should match with raw value")
    void encodedValueShouldMatchWithRawValue ()
    {
        ConfirmationCode raw = ConfirmationCode.from("0".repeat(ConfirmationCodePolicy.LENGTH));
        EncodedConfirmationCode encoded = encoder.encode(raw);

        assertTrue(encoder.matches(raw, encoded));
    }

    @Test
    @DisplayName("Encoded value should not match with wrong raw value")
    void encodedValueShouldNotMatchWithWrongRawValue ()
    {
        ConfirmationCode raw1 = ConfirmationCode.from("0".repeat(ConfirmationCodePolicy.LENGTH));
        ConfirmationCode raw2 = ConfirmationCode.from("1".repeat(ConfirmationCodePolicy.LENGTH));
        EncodedConfirmationCode encoded = encoder.encode(raw1);

        assertFalse(encoder.matches(raw2, encoded));
    }
}
