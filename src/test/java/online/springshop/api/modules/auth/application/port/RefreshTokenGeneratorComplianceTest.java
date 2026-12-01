package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.session.valueobject.RefreshToken;
import online.springshop.api.modules.auth.infrastructure.generator.RefreshTokenGeneratorSecureRandomAdapter;
import online.springshop.api.testsupport.AbstractSpringUnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

@Import(RefreshTokenGeneratorSecureRandomAdapter.class)
@DisplayName("Refresh token generator compliance tests")
class RefreshTokenGeneratorComplianceTest extends AbstractSpringUnitTest
{
    @Autowired
    private RefreshTokenGenerator generator;

    @Test
    @DisplayName("Should generate refresh token")
    void shouldGenerateRefreshToken ()
    {
        RefreshToken refreshToken = generator.generate();

        assertNotNull(refreshToken);
        assertNotNull(refreshToken.getValue());
    }
}