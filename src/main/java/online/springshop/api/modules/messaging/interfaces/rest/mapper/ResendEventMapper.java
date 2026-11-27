package online.springshop.api.modules.messaging.interfaces.rest.mapper;

import online.springshop.api.modules.messaging.application.model.MailDeliveryStatusUpdateEvent;
import online.springshop.api.modules.messaging.domain.mail.MailDeliveryStatus;
import online.springshop.api.modules.messaging.domain.mail.MailProviderId;
import online.springshop.api.modules.messaging.interfaces.rest.request.ResendEvent;
import org.springframework.stereotype.Component;

@Component
public class ResendEventMapper
{
    public MailDeliveryStatusUpdateEvent map (ResendEvent resendEvent)
    {
        return new MailDeliveryStatusUpdateEvent(
            new MailProviderId(resendEvent.data().emailId()),
            mapStatus(resendEvent.type()),
            resendEvent.createdAt()
        );
    }

    private MailDeliveryStatus mapStatus (String resendEventType)
    {
        return switch (resendEventType)
        {
            case "email.sent" -> MailDeliveryStatus.SENT;
            case "email.delivered" -> MailDeliveryStatus.DELIVERED;
            case "email.delivery_delayed" -> MailDeliveryStatus.DELIVERY_DELAYED;
            case "email.failed" -> MailDeliveryStatus.FAILED;
            case "email.suppressed" -> MailDeliveryStatus.SUPPRESSED;
            case "email.bounced" -> MailDeliveryStatus.BOUNCED;
            default -> throw new UnsupportedOperationException(
                "Unsupported event type: " + resendEventType
            );
        };
    }
}
