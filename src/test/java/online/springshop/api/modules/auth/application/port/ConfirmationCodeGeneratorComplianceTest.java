package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.useraction.valueobject.ConfirmationCode;
import online.springshop.api.modules.auth.infrastructure.generator.ConfirmationCodeGeneratorSecureRandomAdapter;
import online.springshop.api.testsupport.AbstractSpringUnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

@Import(ConfirmationCodeGeneratorSecureRandomAdapter.class)
@DisplayName("Confirmation code generator compliance tests")
class ConfirmationCodeGeneratorComplianceTest extends AbstractSpringUnitTest
{
    @Autowired
    private ConfirmationCodeGenerator generator;

    @Test
    @DisplayName("Should generate confirmation code")
    void shouldGenerateConfirmationCode ()
    {
        ConfirmationCode code = generator.generate();

        assertNotNull(code);

        for (char c : code.getValue().toCharArray())
            assertTrue(c >= '0' && c <= '9');
    }
}
