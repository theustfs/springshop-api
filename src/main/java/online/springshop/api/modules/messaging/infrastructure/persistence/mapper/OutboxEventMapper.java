package online.springshop.api.modules.messaging.infrastructure.persistence.mapper;

import online.springshop.api.modules.messaging.application.model.OutboxEvent;
import online.springshop.api.modules.messaging.infrastructure.persistence.entity.OutboxEventEntity;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface OutboxEventMapper
{
    OutboxEvent toModel (OutboxEventEntity entity);

    OutboxEventEntity toEntity (OutboxEvent model);
}
