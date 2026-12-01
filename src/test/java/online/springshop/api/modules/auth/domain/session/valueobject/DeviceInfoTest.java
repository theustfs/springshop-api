package online.springshop.api.modules.auth.domain.session.valueobject;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Device info tests")
class DeviceInfoTest
{
    @Test
    @DisplayName("Should expose all device characteristics")
    void shouldExposeDeviceCharacteristics ()
    {
        DeviceInfo deviceInfo = new DeviceInfo("Browser", "Engine", "Operating System");

        assertEquals("Browser", deviceInfo.agentName());
        assertEquals("Engine", deviceInfo.layoutEngine());
        assertEquals("Operating System", deviceInfo.operatingSystem());
    }

    @Test
    @DisplayName("Should use all components for equality")
    void shouldUseComponentsForEquality ()
    {
        assertEquals(
            new DeviceInfo("Browser", "Engine", "OS"),
            new DeviceInfo("Browser", "Engine", "OS")
        );
        assertEquals(
            new DeviceInfo("Browser", "Engine", "OS").hashCode(),
            new DeviceInfo("Browser", "Engine", "OS").hashCode()
        );
        assertNotEquals(
            new DeviceInfo("Browser", "Engine", "OS"),
            new DeviceInfo("Browser", "Other engine", "OS")
        );
    }
}
