package online.springshop.api.modules.messaging.application.model;

import online.springshop.api.modules.messaging.domain.mail.MailDeliveryStatus;
import online.springshop.api.modules.messaging.domain.mail.MailProviderId;

import java.time.Instant;

public record MailDeliveryStatusUpdateEvent (
    MailProviderId providerId,
    MailDeliveryStatus status,
    Instant providerStatusChangedAt
)
{

}
