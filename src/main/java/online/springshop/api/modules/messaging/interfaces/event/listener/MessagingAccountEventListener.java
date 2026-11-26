package online.springshop.api.modules.messaging.interfaces.event.listener;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.messaging.application.port.MessagingEventRepository;
import online.springshop.api.modules.messaging.domain.event.MessagingEvent;
import online.springshop.api.modules.messaging.domain.event.MessagingEventStatus;
import online.springshop.api.modules.messaging.domain.event.exception.MessagingEventProcessingException;
import online.springshop.api.modules.messaging.infrastructure.event.rabbitmq.constants.RabbitQueues;
import online.springshop.api.modules.messaging.interfaces.event.dispatcher.AccountOperationEventDispatcher;
import online.springshop.api.shared.event.account.AccountEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class MessagingAccountEventListener
{
    private final Clock appClock;
    private final AccountOperationEventDispatcher dispatcher;
    private final MessagingEventRepository messagingEventRepository;
    private final PlatformTransactionManager transactionManager;

    @Transactional(noRollbackFor = MessagingEventProcessingException.class)
    @RabbitListener(
        queues = RabbitQueues.MESSAGING_ACCOUNT_QUEUE,
        containerFactory = "accountOperationListenerContainerFactory"
    )
    public void listen (AccountEvent event)
    {
        Optional<MessagingEvent> existingMessagingEvent = messagingEventRepository.findByIdAndLock(event.getIdempotencyKey());

        if (existingMessagingEvent.isPresent() && existingMessagingEvent.get().getStatus() != MessagingEventStatus.FAILED)
            return;

        MessagingEvent messagingEvent = existingMessagingEvent.orElse(MessagingEvent.from(event.getIdempotencyKey(), appClock));
        messagingEvent.updateStatus(MessagingEventStatus.PROCESSING, appClock);

        // save already existing messaging event into the current transaction
        if (existingMessagingEvent.isPresent())
            messagingEventRepository.save(messagingEvent);

        // try to save and claim a new messaging event
        if (existingMessagingEvent.isEmpty() && !saveAndClaimInSeparateTransaction(messagingEvent))
            return;

        try
        {
            dispatcher.dispatch(event);

            messagingEvent.updateStatus(MessagingEventStatus.PROCESSED, appClock);
            messagingEventRepository.save(messagingEvent);
        }
        catch (Exception ex)
        {
            messagingEvent.updateStatus(MessagingEventStatus.FAILED, appClock);
            messagingEventRepository.save(messagingEvent);

            throw new MessagingEventProcessingException("Failed to process event", ex);
        }
    }

    private boolean saveAndClaimInSeparateTransaction (MessagingEvent messagingEvent)
    {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        return Boolean.TRUE.equals(transaction.execute(s -> messagingEventRepository.saveAndClaim(messagingEvent)));
    }
}
