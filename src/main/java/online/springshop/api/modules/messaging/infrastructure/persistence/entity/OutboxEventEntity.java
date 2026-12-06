package online.springshop.api.modules.messaging.infrastructure.persistence.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.*;
import online.springshop.api.modules.messaging.application.model.OutboxEventType;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "outbox_events")
public class OutboxEventEntity
{
    @Id
    private UUID id;

    @Column(updatable = false)
    @Enumerated(EnumType.STRING)
    private OutboxEventType type;

    @Column(updatable = false)
    private int version;

    private int attempts;

    @Column(updatable = false)
    private Instant occurredAt;

    private Instant lastError;

    private Instant publishedAt;

    @Column(updatable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private JsonNode payload;
}
