package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.infrastructure.security.useragent.UserAgentAnalyzerYauaaAdapter;
import online.springshop.api.testsupport.AbstractSpringUnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

@Import(UserAgentAnalyzerYauaaAdapter.class)
@DisplayName("Agent analyzer compliance tests")
class UserAgentAnalyzerComplianceTest extends AbstractSpringUnitTest
{
    @Autowired
    private UserAgentAnalyzer userAgentAnalyzer;

    @Test
    @DisplayName("Should extract device info from user agent")
    void shouldExtractDeviceInfoFromUserAgent ()
    {
        String userAgent = "Mozilla/5.0 (Linux; Android 7.0; Nexus 6 Build/NBD90Z) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/53.0.2785.124 Mobile Safari/537.36";

        DeviceInfo deviceInfo = userAgentAnalyzer.extract(userAgent);

        assertNotNull(deviceInfo);
        assertEquals("Chrome", deviceInfo.agentName());
        assertEquals("Browser", deviceInfo.layoutEngine());
        assertEquals("Android", deviceInfo.operatingSystem());
    }
}