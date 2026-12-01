package online.springshop.api.modules.auth.domain.session.valueobject;

import online.springshop.api.modules.auth.domain.session.exception.InvalidRefreshTokenException;
import online.springshop.api.modules.auth.domain.session.policy.RefreshTokenPolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Refresh token tests")
class RefreshTokenTest
{
    private static final String VALID_VALUE = "a".repeat(RefreshTokenPolicy.LENGTH);

    @Nested
    @DisplayName("Untrusted input validation")
    class UntrustedInputValidation
    {
        @Test
        @DisplayName("Should accept a token with the required length")
        void shouldAcceptValidToken ()
        {
            RefreshToken token = RefreshToken.of(VALID_VALUE);

            assertEquals(VALID_VALUE, token.getValue());
        }

        @Test
        @DisplayName("Should reject null")
        void shouldRejectNull ()
        {
            assertThrows(InvalidRefreshTokenException.class, () -> RefreshToken.of(null));
        }

        @ValueSource(strings = {"", " ", "\t"})
        @ParameterizedTest
        @DisplayName("Should reject blank values")
        void shouldRejectBlank (String value)
        {
            assertThrows(
                InvalidRefreshTokenException.class,
                () -> RefreshToken.of(value)
            );
        }

        @Test
        @DisplayName("Should reject values with the wrong length")
        void shouldRejectWrongLength ()
        {
            assertThrows(
                InvalidRefreshTokenException.class,
                () -> RefreshToken.of("a".repeat(RefreshTokenPolicy.LENGTH - 1))
            );
            assertThrows(
                InvalidRefreshTokenException.class,
                () -> RefreshToken.of("a".repeat(RefreshTokenPolicy.LENGTH + 1))
            );
        }
    }

    @Nested
    @DisplayName("Trusted input validation")
    class TrustedInputValidation
    {
        @Test
        @DisplayName("Should accept a token with the required length")
        void shouldAcceptValidToken ()
        {
            RefreshToken token = RefreshToken.from(VALID_VALUE);

            assertEquals(VALID_VALUE, token.getValue());
        }

        @Test
        @DisplayName("Should reject null")
        void shouldRejectNull ()
        {
            assertThrows(
                NullPointerException.class,
                () -> RefreshToken.from(null)
            );
        }

        @ValueSource(strings = {"", " ", "\t"})
        @ParameterizedTest
        @DisplayName("Should reject blank values")
        void shouldRejectBlank (String value)
        {
            assertThrows(
                IllegalArgumentException.class,
                () -> RefreshToken.from(value)
            );
        }

        @Test
        @DisplayName("Should reject values with the wrong length")
        void shouldRejectWrongLength ()
        {
            assertThrows(
                IllegalArgumentException.class,
                () -> RefreshToken.from("a".repeat(RefreshTokenPolicy.LENGTH - 1))
            );
            assertThrows(IllegalArgumentException.class,
                () -> RefreshToken.from("a".repeat(RefreshTokenPolicy.LENGTH + 1))
            );
        }
    }

    @Nested
    @DisplayName("Equals and hash code tests")
    class EqualsAndHashCodeTests
    {
        @Test
        @DisplayName("Should compare tokens by value")
        void shouldCompareTokensByValue ()
        {
            RefreshToken first = RefreshToken.from(VALID_VALUE);
            RefreshToken second = RefreshToken.of(VALID_VALUE);

            assertEquals(first, second);
            assertEquals(first.hashCode(), second.hashCode());
            assertNotEquals(first, RefreshToken.from("b".repeat(RefreshTokenPolicy.LENGTH)));
        }
    }
}
