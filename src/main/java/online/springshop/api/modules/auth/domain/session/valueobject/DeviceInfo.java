package online.springshop.api.modules.auth.domain.session.valueobject;

/** Describes device characteristics inferred from a client user-agent string. */
public record DeviceInfo (
    String agentName,
    String layoutEngine,
    String operatingSystem
)
{

}
