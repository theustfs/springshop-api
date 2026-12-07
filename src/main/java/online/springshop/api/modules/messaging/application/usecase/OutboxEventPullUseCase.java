package online.springshop.api.modules.messaging.application.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import online.springshop.api.configuration.AppProperties;
import online.springshop.api.modules.messaging.application.model.OutboxEvent;
import online.springshop.api.modules.messaging.application.port.OutboxEventPublisher;
import online.springshop.api.modules.messaging.application.port.OutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxEventPullUseCase
{
    private final OutboxEventRepository outboxEventRepository;
    private final OutboxEventPublisher outboxEventPublisher;
    private final AppProperties appProperties;
    private final Clock appClock;

    @Transactional
    public void pullEvents ()
    {
        List<OutboxEvent> events = outboxEventRepository.findUnpublishedOutboxEvents(appProperties.OUTBOX().pullingBatchSize());

        events.forEach(event -> {
            try
            {
                outboxEventPublisher.publish(event);

                event.setPublishedAt(appClock);
            }
            catch (Exception ex)
            {
                event.incrementAttempts(appClock);

                log.warn(
                    "Outbox event {} publish attempt {} failed ({})",
                    event.getId(),
                    event.getAttempts(),
                    ex.getClass().getSimpleName()
                );
            }
            finally
            {
                outboxEventRepository.save(event);
            }
        });
    }
}
