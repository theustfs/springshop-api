package online.springshop.api.modules.auth.infrastructure.persistence.mapper;

import com.fasterxml.uuid.Generators;
import online.springshop.api.modules.auth.domain.session.Session;
import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;
import online.springshop.api.modules.auth.infrastructure.persistence.embeddable.DeviceInfoEmbeddable;
import online.springshop.api.modules.auth.infrastructure.persistence.entity.SessionEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Session mapper tests")
class SessionMapperTest
{
    private final SessionMapper mapper = Mappers.getMapper(SessionMapper.class);

    @Nested
    @DisplayName("Domain to entity mapping tests")
    class DomainToEntityMappingTests
    {
        @Test
        @DisplayName("Should map domain to entity")
        void shouldMapDomainToEntity ()
        {
            Instant now = Instant.now();

            DeviceInfo deviceInfo = new DeviceInfo(
                "Chrome",
                "Browser",
                "Linux"
            );
            EncodedRefreshToken encodedRefreshToken = EncodedRefreshToken.from("encodedRefreshToken");
            Session domain = Session.restore(
                encodedRefreshToken,
                Generators.timeBasedEpochGenerator().generate(),
                deviceInfo,
                now,
                now.plusSeconds(60),
                now.plusSeconds(30)
            );

            SessionEntity entity = mapper.toEntity(domain);

            assertNotNull(entity);
            assertEquals(domain.getEncodedRefreshToken().getValue(), entity.getEncodedRefreshToken());
            assertEquals(domain.getAccountId(), entity.getAccountId());

            assertEquals(domain.getDeviceInfo().agentName(), entity.getDeviceInfo().getAgentName());
            assertEquals(domain.getDeviceInfo().layoutEngine(), entity.getDeviceInfo().getLayoutEngine());
            assertEquals(domain.getDeviceInfo().operatingSystem(), entity.getDeviceInfo().getOperatingSystem());

            assertEquals(domain.getCreatedAt(), entity.getCreatedAt());
            assertEquals(domain.getExpiresAt(), entity.getExpiresAt());
            assertEquals(domain.getRevokedAt(), entity.getRevokedAt());
        }

        @Test
        @DisplayName("Should return null when domain is null")
        void shouldReturnNullWhenDomainIsNull ()
        {
            assertNull(mapper.toEntity(null));
        }
    }

    @Nested
    @DisplayName("Entity to domain mapping tests")
    class EntityToDomainMappingTests
    {
        @Test
        @DisplayName("Should map entity to domain")
        void shouldMapEntityToDomain ()
        {
            Instant now = Instant.now();

            DeviceInfoEmbeddable deviceInfoEmbeddable = new DeviceInfoEmbeddable(
                "Chrome",
                "Browser",
                "Linux"
            );
            String encodedRefreshToken = "encodedRefreshToken";
            SessionEntity entity = new SessionEntity(
                encodedRefreshToken,
                Generators.timeBasedEpochGenerator().generate(),
                deviceInfoEmbeddable,
                now,
                now.plusSeconds(60),
                now.plusSeconds(30)
            );

            Session domain = mapper.toDomain(entity);

            assertNotNull(domain);
            assertEquals(entity.getEncodedRefreshToken(), domain.getEncodedRefreshToken().getValue());
            assertEquals(entity.getAccountId(), domain.getAccountId());

            assertEquals(entity.getDeviceInfo().getAgentName(), domain.getDeviceInfo().agentName());
            assertEquals(entity.getDeviceInfo().getLayoutEngine(), domain.getDeviceInfo().layoutEngine());
            assertEquals(entity.getDeviceInfo().getOperatingSystem(), domain.getDeviceInfo().operatingSystem());

            assertEquals(entity.getCreatedAt(), domain.getCreatedAt());
            assertEquals(entity.getExpiresAt(), domain.getExpiresAt());
            assertEquals(entity.getRevokedAt(), domain.getRevokedAt());
        }

        @Test
        @DisplayName("Should return null when domain entity is null")
        void shouldReturnNullWhenEntityIsNull ()
        {
            assertNull(mapper.toDomain(null));
        }
    }
}
