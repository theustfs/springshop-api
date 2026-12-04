package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.account.valueobject.EncodedPassword;
import online.springshop.api.modules.auth.domain.account.valueobject.Password;

public interface PasswordEncoder
{
    /**
     * Encodes a password for storage without exposing the raw password in the
     * returned value. Implementations should use a password hashing algorithm
     * suitable for credential storage; the encoded value is not reversible.
     *
     * @param password the raw password to encode
     * @return the encoded representation of the password
     */
    EncodedPassword encode (Password password);

    /**
     * Checks a raw password against a previously encoded password. The
     * implementation performs the comparison using the encoded value's
     * algorithm and parameters; callers should not compare encoded strings
     * directly because secure encoders may produce a different value each
     * time the same password is encoded.
     *
     * @param raw the raw password to check
     * @param encoded the stored encoded password to check against
     * @return {@code true} if the raw password matches the encoded password;
     *         {@code false} otherwise
     */
    boolean matches (Password raw, EncodedPassword encoded);
}
