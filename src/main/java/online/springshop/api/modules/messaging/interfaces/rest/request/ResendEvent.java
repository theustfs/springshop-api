package online.springshop.api.modules.messaging.interfaces.rest.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ResendEvent (
    String type,

    @JsonProperty(value = "created_at")
    Instant createdAt,
    Data data
)
{
    public record Data (
        @JsonProperty(value = "email_id")
        UUID emailId
    )
    {

    }
}
