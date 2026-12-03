package online.springshop.api.modules.auth.infrastructure.security.useragent;

import nl.basjes.parse.useragent.UserAgent;
import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.application.port.UserAgentAnalyzer;
import org.springframework.stereotype.Component;

/**
 * YAUAA-backed implementation of {@link UserAgentAnalyzer} for session device metadata.
 * Only the agent name, layout-engine class, and operating-system name are requested
 * from the parser.
 */
@Component
public class UserAgentAnalyzerYauaaAdapter implements UserAgentAnalyzer
{
    private static final nl.basjes.parse.useragent.UserAgentAnalyzer analyzer = nl.basjes.parse.useragent.UserAgentAnalyzer.newBuilder()
        .withFields(UserAgent.AGENT_NAME, UserAgent.OPERATING_SYSTEM_NAME, UserAgent.LAYOUT_ENGINE_CLASS)
        .build();

    @Override
    public DeviceInfo extract (String userAgent)
    {
        UserAgent.ImmutableUserAgent iua = analyzer.parse(userAgent);

        return new DeviceInfo(
            iua.get(UserAgent.AGENT_NAME).getValue(),
            iua.get(UserAgent.LAYOUT_ENGINE_CLASS).getValue(),
            iua.get(UserAgent.OPERATING_SYSTEM_NAME).getValue()
        );
    }
}
