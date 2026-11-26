package online.springshop.api.modules.messaging.interfaces.event.listener;

import com.fasterxml.uuid.Generators;
import online.springshop.api.modules.messaging.infrastructure.event.rabbitmq.constants.RabbitQueues;
import online.springshop.api.shared.event.account.AccountEvent;
import online.springshop.api.shared.event.account.AccountRegisteredEvent;
import online.springshop.api.shared.idempotency.IdempotencyKey;
import online.springshop.api.testsupport.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.time.Duration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;

@DisplayName("Messaging account event listener integration tests")
class MessagingAccountEventListenerIntegrationTest extends AbstractIntegrationTest
{
    @MockitoSpyBean
    private MessagingAccountEventListener listener;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    private AccountRegisteredEvent createAccountRegisteredEvent ()
    {
        return new AccountRegisteredEvent(
            new IdempotencyKey(Generators.timeBasedEpochGenerator().generate()),
            "test@example.com",
            "000000",
            Duration.ofMinutes(1)
        );
    }

    @Test
    @DisplayName("Should listen to MESSAGING_ACCOUNT_QUEUE")
    void shouldListenToMessagingAccountQueue ()
    {
        AccountRegisteredEvent event = createAccountRegisteredEvent();

        doNothing()
            .when(listener)
            .listen(any(AccountEvent.class));

        rabbitTemplate.convertAndSend(RabbitQueues.MESSAGING_ACCOUNT_QUEUE, event);

        Awaitility.await()
            .atMost(Duration.ofSeconds(5))
            .untilAsserted(
                () -> verify(listener).listen(
                    argThat(received -> received.getIdempotencyKey().equals(event.getIdempotencyKey()
                        )
                    )
                )
            );
    }
}