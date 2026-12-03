package online.springshop.api.modules.auth.infrastructure.persistence.repository;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.auth.application.port.SessionRepository;
import online.springshop.api.modules.auth.domain.session.Session;
import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;
import online.springshop.api.modules.auth.infrastructure.persistence.mapper.SessionMapper;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SessionRepositoryJpaAdapter implements SessionRepository
{
    private final SessionJpaRepository repository;
    private final SessionMapper sessionMapper;

    @Override
    public void save (Session session)
    {
        repository.save(sessionMapper.toEntity(session));
    }

    @Override
    public Optional<Session> findByEncodedRefreshToken (EncodedRefreshToken encodedRefreshToken)
    {
        return repository.findById(encodedRefreshToken.getValue())
            .map(sessionMapper::toDomain);
    }

    @Override
    public List<Session> findByAccountId (UUID accountId)
    {
        return repository.findAllByAccountId(accountId)
            .stream().map(sessionMapper::toDomain).toList();
    }

    @Override
    public int deleteOldExpiredSessions (Instant threshold, int batchSize)
    {
        return repository.deleteOldExpiredSessions(threshold, batchSize);
    }

    @Override
    public int deleteOldRevokedSessions (Instant threshold, int batchSize)
    {
        return repository.deleteOldRevokedSessions(threshold, batchSize);
    }
}
