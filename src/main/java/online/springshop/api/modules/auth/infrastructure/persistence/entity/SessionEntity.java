package online.springshop.api.modules.auth.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import online.springshop.api.modules.auth.infrastructure.persistence.embeddable.DeviceInfoEmbeddable;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "sessions")
public class SessionEntity
{
    @Id
    private String encodedRefreshToken;

    @Column(updatable = false)
    private UUID accountId;

    @Embedded
    private DeviceInfoEmbeddable deviceInfo;

    @Column(updatable = false)
    private Instant createdAt;

    @Column(updatable = false)
    private Instant expiresAt;

    private Instant revokedAt;

    @Override
    public boolean equals (Object object)
    {
        if (object == null)
            return false;

        if ((!(object instanceof SessionEntity that)))
            return false;

        return encodedRefreshToken.equals(that.getEncodedRefreshToken());
    }

    @Override
    public int hashCode ()
    {
        return encodedRefreshToken.hashCode();
    }
}
