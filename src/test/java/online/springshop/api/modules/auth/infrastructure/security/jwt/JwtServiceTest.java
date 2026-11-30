package online.springshop.api.modules.auth.infrastructure.security.jwt;

import online.springshop.api.configuration.AppProperties;
import online.springshop.api.modules.auth.domain.account.Role;
import online.springshop.api.modules.auth.domain.account.valueobject.Email;
import online.springshop.api.modules.auth.infrastructure.security.model.UserCredentials;
import online.springshop.api.modules.auth.infrastructure.security.exception.ExpiredAccessTokenException;
import online.springshop.api.modules.auth.infrastructure.security.exception.InvalidAccessTokenException;
import online.springshop.api.modules.auth.infrastructure.security.exception.MalformedAccessTokenException;
import online.springshop.api.modules.auth.infrastructure.security.model.AccessToken;
import online.springshop.api.testsupport.AbstractSpringUnitTest;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Import(JwtService.class)
@DisplayName("Jwt service tests")
class JwtServiceTest extends AbstractSpringUnitTest
{
    @Autowired
    private AppProperties appProperties;

    @Autowired
    private JwtService jwtService;

    private static final UUID ACCOUNT_ID = UUID.randomUUID();
    private static final Email ACCOUNT_EMAIL = Email.restore("test@example.com");
    private static final Role ROLE = Role.ADMIN;

    @Test
    @DisplayName("Should generate access token")
    void shouldGenerateAccessToken ()
    {
        AccessToken accessToken = jwtService.generateAccessToken(ACCOUNT_ID, ACCOUNT_EMAIL, ROLE);

        assertNotNull(accessToken);
        assertNotNull(accessToken.value());
        assertFalse(accessToken.value().isEmpty());
    }

    @Test
    @DisplayName("Should reject expired access token")
    void shouldRejectExpiredAccessToken ()
    {
        AccessToken accessToken = jwtService.generateAccessToken(ACCOUNT_ID, ACCOUNT_EMAIL, ROLE);

        Awaitility.await()
            .atMost(appProperties.SECURITY().accessTokenDuration().plusMillis(500))
            .pollDelay(Duration.ofMillis(500))
            .untilAsserted(
                () -> assertThrows(ExpiredAccessTokenException.class, () -> jwtService.extractUserCredentials(accessToken))
            );
    }

    @Test
    @DisplayName("Should reject malformed access token")
    void shouldRejectMalformedAccessToken ()
    {
        AccessToken accessToken = jwtService.generateAccessToken(ACCOUNT_ID, ACCOUNT_EMAIL, ROLE);

        String modifiedToken = accessToken.value()
            .replaceFirst("\\.", "a");

        AccessToken modifiedAccessToken = new AccessToken(modifiedToken);

        assertThrows(
            MalformedAccessTokenException.class,
            () -> jwtService.extractUserCredentials(modifiedAccessToken)
        );
    }

    @Test
    @DisplayName("Should reject modified access token")
    void shouldRejectModifiedAccessToken ()
    {
        AccessToken accessToken = jwtService.generateAccessToken(ACCOUNT_ID, ACCOUNT_EMAIL, ROLE);

        String[] parts = accessToken.value().split("\\.", -1);
        parts[2] = parts[2].charAt(0) == 'a' ?
            parts[2].replaceFirst("\\w", "b") : parts[2].replaceFirst("\\w", "a");

        AccessToken modifiedAccessToken = new AccessToken(String.join(".", parts));

        assertThrows(
            InvalidAccessTokenException.class,
            () -> jwtService.extractUserCredentials(modifiedAccessToken)
        );
    }

    @Test
    @DisplayName("Should extract user credentials from access tokens")
    void shouldExtractUserCredentialsFromAccessTokens ()
    {
        AccessToken accessToken = jwtService.generateAccessToken(ACCOUNT_ID, ACCOUNT_EMAIL, ROLE);

        UserCredentials userCredentials = jwtService.extractUserCredentials(accessToken);

        assertNotNull(userCredentials);
        assertEquals(ACCOUNT_ID, userCredentials.id());
        assertEquals(ACCOUNT_EMAIL, userCredentials.email());
        assertEquals(ROLE, userCredentials.role());
    }
}