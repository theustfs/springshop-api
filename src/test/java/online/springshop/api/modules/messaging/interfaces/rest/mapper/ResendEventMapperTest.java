package online.springshop.api.modules.messaging.interfaces.rest.mapper;

import online.springshop.api.modules.messaging.application.model.MailDeliveryStatusUpdateEvent;
import online.springshop.api.modules.messaging.domain.mail.MailDeliveryStatus;
import online.springshop.api.modules.messaging.interfaces.rest.request.ResendEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Resend event mapper tests")
class ResendEventMapperTest
{
    private final ResendEventMapper mapper = new ResendEventMapper();
    private static final Instant NOW = Instant.now();

    static Stream<Arguments> getEventStatusPair ()
    {
        return Stream.of(
            Arguments.arguments("email.sent", MailDeliveryStatus.SENT),
            Arguments.arguments("email.delivered", MailDeliveryStatus.DELIVERED),
            Arguments.arguments("email.delivery_delayed", MailDeliveryStatus.DELIVERY_DELAYED),
            Arguments.arguments("email.bounced", MailDeliveryStatus.BOUNCED),
            Arguments.arguments("email.failed", MailDeliveryStatus.FAILED),
            Arguments.arguments("email.suppressed", MailDeliveryStatus.SUPPRESSED)
        );
    }

    @Test
    @DisplayName("Should map event")
    void shouldMapEvent ()
    {
        ResendEvent resendEvent = new ResendEvent(
            "email.sent",
            NOW,
            new ResendEvent.Data(UUID.randomUUID())
        );

        MailDeliveryStatusUpdateEvent statusUpdateEvent = mapper.map(resendEvent);

        assertNotNull(statusUpdateEvent);
        assertEquals(MailDeliveryStatus.SENT, statusUpdateEvent.status());
        assertEquals(resendEvent.data().emailId(), statusUpdateEvent.providerId().value());
        assertEquals(resendEvent.createdAt(), statusUpdateEvent.providerStatusChangedAt());
    }

    @MethodSource("getEventStatusPair")
    @ParameterizedTest(name = "{0} -> {1}")
    @DisplayName("Should map event status")
    void shouldMapEventStatus (String resendType, MailDeliveryStatus expectedStatus)
    {
        ResendEvent resendEvent = new ResendEvent(
            resendType,
            NOW,
            new ResendEvent.Data(UUID.randomUUID())
        );

        MailDeliveryStatusUpdateEvent statusUpdateEvent = mapper.map(resendEvent);

        assertEquals(expectedStatus, statusUpdateEvent.status());
    }
}
