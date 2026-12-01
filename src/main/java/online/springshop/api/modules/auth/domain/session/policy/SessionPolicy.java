package online.springshop.api.modules.auth.domain.session.policy;

import java.time.Duration;

/** Defines fixed lifecycle rules for authentication sessions. */
public final class SessionPolicy
{
    /** Lifetime assigned to a newly created session. */
    public static final Duration SESSION_DURATION = Duration.ofDays(28);

    private SessionPolicy () {}
}
