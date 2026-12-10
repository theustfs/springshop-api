package online.springshop.api.modules.auth.infrastructure.security.model;

import online.springshop.api.modules.auth.application.model.AccessToken;
import online.springshop.api.modules.auth.infrastructure.security.exception.InvalidAccessTokenException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Access token tests")
class AccessTokenTest
{
    @Test
    @DisplayName("Should reject null value")
    void shouldRejectNullValue ()
    {
        assertThrows(
            InvalidAccessTokenException.class,
            () -> new AccessToken(null)
        );
    }

    @ValueSource(strings = {
        "",
        " ",
        "  "
    })
    @ParameterizedTest(name = "{index}: ''{0}''")
    @DisplayName("Should reject blank values")
    void shouldRejectBlankValues (String value)
    {
        assertThrows(
            InvalidAccessTokenException.class,
            () -> new AccessToken(value)
        );
    }

    @Test
    @DisplayName("Should store value")
    void shouldStoreValue ()
    {
        String value = UUID.randomUUID().toString();

        AccessToken accessToken = new AccessToken(value);

        assertEquals(value, accessToken.value());
    }
}