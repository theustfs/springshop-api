package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;

/**
 * Application boundary for deriving session device metadata from a client user-agent value.
 * Implementations may use different parsing libraries while returning the same domain type.
 */
public interface UserAgentAnalyzer
{
    /**
     * Analyzes a user-agent header value and extracts the device characteristics represented
     * by {@link DeviceInfo}.
     *
     * @param userAgent the value of the client's {@code User-Agent} HTTP header
     * @return inferred agent, layout-engine, and operating-system metadata
     */
    DeviceInfo extract (String userAgent);
}
