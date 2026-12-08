package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.useraction.valueobject.ConfirmationCode;

public interface ConfirmationCodeGenerator
{
    /**
     * Generates confirmation codes
     * @return new {@code ConfirmationCode}
     */
    ConfirmationCode generate ();
}
