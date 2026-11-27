package online.springshop.api.modules.messaging.application.usecase;

import com.fasterxml.uuid.Generators;
import online.springshop.api.modules.messaging.application.model.MailDeliveryStatusUpdateEvent;
import online.springshop.api.modules.messaging.application.port.MailDeliveryRepository;
import online.springshop.api.modules.messaging.domain.mail.MailDelivery;
import online.springshop.api.modules.messaging.domain.mail.MailDeliveryStatus;
import online.springshop.api.modules.messaging.domain.mail.MailProviderId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UpdateMailDeliveryStatusUseCaseUnitTest
{
    @Mock
    private Clock appClock;

    @Mock
    private MailDeliveryRepository mailDeliveryRepository;

    @InjectMocks
    private UpdateMailDeliveryStatusUseCase useCase;

    private static final Instant UPDATE_TIME = Instant.now();

    @Test
    @DisplayName("Should update mail delivery status")
    void shouldUpdateMailDeliveryStatus ()
    {
        MailProviderId providerId = new MailProviderId(Generators.timeBasedEpochGenerator().generate());

        MailDelivery mailDelivery = mock(MailDelivery.class);
        MailDeliveryStatusUpdateEvent statusUpdateEvent = new MailDeliveryStatusUpdateEvent(
            providerId,
            MailDeliveryStatus.DELIVERED,
            UPDATE_TIME
        );

        when(mailDeliveryRepository.findByProviderIdAndLock(providerId))
            .thenReturn(Optional.of(mailDelivery));

        useCase.updateMailDeliveryStatus(statusUpdateEvent);

        verify(mailDeliveryRepository, times(1))
            .findByProviderIdAndLock(providerId);
        verify(mailDelivery, times(1))
            .updateStatus(statusUpdateEvent.status(), statusUpdateEvent.providerStatusChangedAt(), appClock);
        verify(mailDeliveryRepository, times(1))
            .save(mailDelivery);

        verifyNoMoreInteractions(mailDeliveryRepository, mailDelivery);
    }

    @Test
    @DisplayName("Should fail when mail delivery record does not exist")
    void shouldFailWhenMailDeliveryRecordDoesNotExist ()
    {
        MailProviderId providerId = new MailProviderId(Generators.timeBasedEpochGenerator().generate());

        MailDeliveryStatusUpdateEvent statusUpdateEvent = new MailDeliveryStatusUpdateEvent(
            providerId,
            MailDeliveryStatus.DELIVERED,
            UPDATE_TIME
        );

        when(mailDeliveryRepository.findByProviderIdAndLock(providerId))
            .thenReturn(Optional.empty());

        assertThrows(
            NoSuchElementException.class,
            () -> useCase.updateMailDeliveryStatus(statusUpdateEvent)
        );

        verify(mailDeliveryRepository, times(1))
            .findByProviderIdAndLock(providerId);
        verify(mailDeliveryRepository, never())
            .save(any());

        verifyNoMoreInteractions(mailDeliveryRepository);
    }
}