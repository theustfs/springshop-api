package online.springshop.api.modules.messaging.application.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum OutboxEventType
{
    ACCOUNT_OPERATION("account.operation");

    private final String value;
}
