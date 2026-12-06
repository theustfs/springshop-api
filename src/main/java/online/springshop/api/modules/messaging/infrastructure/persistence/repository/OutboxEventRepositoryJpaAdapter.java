package online.springshop.api.modules.messaging.infrastructure.persistence.repository;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.messaging.application.model.OutboxEvent;
import online.springshop.api.modules.messaging.application.port.OutboxEventRepository;
import online.springshop.api.modules.messaging.infrastructure.persistence.mapper.OutboxEventMapper;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OutboxEventRepositoryJpaAdapter implements OutboxEventRepository
{
    private final OutboxEventMapper mapper;
    private final OutboxEventJpaRepository repository;

    @Override
    public void save (OutboxEvent event)
    {
        repository.save(mapper.toEntity(event));
    }

    @Override
    public Optional<OutboxEvent> findById (UUID id)
    {
        return repository.findById(id)
            .map(mapper::toModel);
    }

    @Override
    public Optional<OutboxEvent> findByIdAndLock (UUID id)
    {
        return repository.findByIdAndLock(id)
            .map(mapper::toModel);
    }

    @Override
    public List<OutboxEvent> findUnpublishedOutboxEvents (int batchSize)
    {
        return repository.findUnpublishedOutboxEvents(batchSize)
            .stream()
            .map(mapper::toModel)
            .toList();
    }

    @Override
    public int deletePublishedEvents (Instant threshold, int batchSize)
    {
        return repository.deletePublishedOutboxEvents(threshold, batchSize);
    }
}
