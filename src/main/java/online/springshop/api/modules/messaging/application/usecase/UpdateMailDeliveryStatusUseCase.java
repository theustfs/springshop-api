package online.springshop.api.modules.messaging.application.usecase;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.messaging.application.model.MailDeliveryStatusUpdateEvent;
import online.springshop.api.modules.messaging.application.port.MailDeliveryRepository;
import online.springshop.api.modules.messaging.domain.mail.MailDelivery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class UpdateMailDeliveryStatusUseCase
{
    private final Clock appClock;
    private final MailDeliveryRepository mailDeliveryRepository;

    @Transactional
    public void updateMailDeliveryStatus (MailDeliveryStatusUpdateEvent statusUpdateEvent)
    {
        MailDelivery mailDelivery = mailDeliveryRepository.findByProviderIdAndLock(statusUpdateEvent.providerId())
            .orElseThrow(() -> new NoSuchElementException("Mail delivery record not found"));

        mailDelivery.updateStatus(statusUpdateEvent.status(), statusUpdateEvent.providerStatusChangedAt(), appClock);
        mailDeliveryRepository.save(mailDelivery);
    }
}
