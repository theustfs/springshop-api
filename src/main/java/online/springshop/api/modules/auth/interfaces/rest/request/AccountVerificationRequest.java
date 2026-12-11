package online.springshop.api.modules.auth.interfaces.rest.request;

import java.util.UUID;

public record AccountVerificationRequest (
    UUID accountId,
    String confirmationCode
)
{

}
