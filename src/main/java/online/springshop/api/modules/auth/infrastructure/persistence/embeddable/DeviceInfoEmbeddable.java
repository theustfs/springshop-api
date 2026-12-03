package online.springshop.api.modules.auth.infrastructure.persistence.embeddable;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Embeddable
@NoArgsConstructor
@AllArgsConstructor
public class DeviceInfoEmbeddable
{
    private String agentName;
    private String layoutEngine;
    private String operatingSystem;
}
