package online.springshop.api.modules.auth.infrastructure.persistence.mapper;

import online.springshop.api.modules.auth.domain.session.Session;
import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;
import online.springshop.api.modules.auth.infrastructure.persistence.embeddable.DeviceInfoEmbeddable;
import online.springshop.api.modules.auth.infrastructure.persistence.entity.SessionEntity;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(
    componentModel = MappingConstants.ComponentModel.SPRING
)
public interface SessionMapper
{
    default Session toDomain (SessionEntity entity)
    {
        if (entity == null)
            return null;

        return Session.restore(
            EncodedRefreshToken.from(entity.getEncodedRefreshToken()),
            entity.getAccountId(),
            toValueObject(entity.getDeviceInfo()),
            entity.getCreatedAt(),
            entity.getExpiresAt(),
            entity.getRevokedAt()
        );
    }

    SessionEntity toEntity (Session domain);

    // VOs mapping
    default String map (EncodedRefreshToken encodedRefreshToken)
    {
        return encodedRefreshToken.getValue();
    }

    DeviceInfo toValueObject (DeviceInfoEmbeddable embeddable);

    DeviceInfoEmbeddable toEmbeddable (DeviceInfo valueObject);
}
