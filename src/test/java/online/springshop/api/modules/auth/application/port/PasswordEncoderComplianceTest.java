package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.account.valueobject.EncodedPassword;
import online.springshop.api.modules.auth.domain.account.valueobject.Password;
import online.springshop.api.modules.auth.infrastructure.encoder.PasswordEncoderSpringSecurityAdapter;
import online.springshop.api.modules.auth.infrastructure.security.configuration.PasswordEncoderConfiguration;
import online.springshop.api.testsupport.AbstractSpringUnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

@Import({
    PasswordEncoderSpringSecurityAdapter.class,
    PasswordEncoderConfiguration.class
})
@DisplayName("Password encoder compliance tests")
class PasswordEncoderComplianceTest extends AbstractSpringUnitTest
{
    @Autowired
    private PasswordEncoder encoder;

    @Test
    @DisplayName("Should encode password")
    void shouldEncodePassword ()
    {
        Password raw = Password.restore("password");

        EncodedPassword encoded = encoder.encode(raw);

        assertNotNull(encoded);
        assertNotEquals(raw.getValue(), encoded.getValue());
    }

    @Test
    @DisplayName("Encoded value should match with raw value")
    void encodedValueShouldMatchWithRawValue ()
    {
        Password raw = Password.restore("password");
        EncodedPassword encoded = encoder.encode(raw);

        assertTrue(encoder.matches(raw, encoded));
    }

    @Test
    @DisplayName("Encoded value should not match with wrong raw value")
    void encodedValueShouldNotMatchWithWrongRawValue ()
    {
        Password raw1 = Password.restore("password1");
        Password raw2 = Password.restore("password2");
        EncodedPassword encoded = encoder.encode(raw1);

        assertFalse(encoder.matches(raw2, encoded));
    }
}
