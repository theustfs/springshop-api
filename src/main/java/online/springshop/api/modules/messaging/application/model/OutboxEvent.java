package online.springshop.api.modules.messaging.application.model;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.*;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Setter
@Getter
@Builder
@AllArgsConstructor
public class OutboxEvent
{
    private final UUID id;
    private final OutboxEventType type;
    private final int version;

    @Setter(AccessLevel.NONE)
    private int attempts;

    private final Instant occurredAt;
    private Instant lastError;

    @Setter(AccessLevel.NONE)
    private Instant publishedAt;

    private final JsonNode payload;

    /**
     * Increment the number of attempts to published event and update the {@code lastError} instant.
     * @param clock clock used to determine the current instant
     * @throws NullPointerException if {@code clock is null}
     */
    public void incrementAttempts (Clock clock)
    {
        if (clock == null)
            throw new NullPointerException("Clock must not be null");

        attempts++;
        lastError = clock.instant();
    }

    /**
     * Sets the published at time
     * @param clock clock used to determine the current instant
     * @throws NullPointerException if {@code clock is null}
     */
    public void setPublishedAt (Clock clock)
    {
        if (clock == null)
            throw new NullPointerException("Clock must not be null");

        this.publishedAt = clock.instant();
    }
}
