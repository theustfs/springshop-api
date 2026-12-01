package online.springshop.api.modules.auth.domain.session.valueobject;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Encoded refresh token tests")
class EncodedRefreshTokenTest
{
    @Test
    @DisplayName("Should preserve a non-blank encoded value")
    void shouldPreserveValue ()
    {
        EncodedRefreshToken token = EncodedRefreshToken.from("encoded-value");

        assertEquals("encoded-value", token.getValue());
    }

    @Test
    @DisplayName("Should reject null")
    void shouldRejectNull ()
    {
        assertThrows(
            NullPointerException.class,
            () -> EncodedRefreshToken.from(null)
        );
    }

    @Test
    @DisplayName("Should reject blank values")
    void shouldRejectBlank ()
    {
        assertThrows(
            IllegalArgumentException.class,
            () -> EncodedRefreshToken.from("")
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> EncodedRefreshToken.from(" \t")
        );
    }

    @Test
    @DisplayName("Should use the wrapped value for equality")
    void shouldUseValueForEquality ()
    {
        assertEquals(
            EncodedRefreshToken.from("same"),
            EncodedRefreshToken.from("same")
        );
        assertNotEquals(
            EncodedRefreshToken.from("first"),
            EncodedRefreshToken.from("second")
        );
    }

    @Test
    @DisplayName("Should return matching hash codes for equal values")
    void shouldReturnMatchingHashCodes ()
    {
        EncodedRefreshToken first = EncodedRefreshToken.from("same");
        EncodedRefreshToken second = EncodedRefreshToken.from("same");

        assertEquals(first.hashCode(), second.hashCode());
    }
}
