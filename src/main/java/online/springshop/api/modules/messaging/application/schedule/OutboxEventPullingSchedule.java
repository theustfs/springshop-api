package online.springshop.api.modules.messaging.application.schedule;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.messaging.application.usecase.OutboxEventPullUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class OutboxEventPullingSchedule
{
    private final OutboxEventPullUseCase outboxEventPullUseCase;

    @Scheduled(
        fixedRate = 60,
        initialDelay = 30,
        timeUnit = TimeUnit.SECONDS
    )
    public void pollEvents ()
    {
        outboxEventPullUseCase.pullEvents();
    }
}
