package online.springshop.api.modules.auth.domain.session.policy;

/** Defines validation constraints for raw refresh tokens. */
public final class RefreshTokenPolicy
{
    /** Required token length, measured in Java {@link String} characters. */
    public static int LENGTH = 32;

    private RefreshTokenPolicy () {}
}
