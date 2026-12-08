package online.springshop.api.modules.auth.application.port;

import online.springshop.api.modules.auth.domain.useraction.abstraction.ConfirmationCodeMatcher;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ConfirmationCode;
import online.springshop.api.modules.auth.domain.useraction.valueobject.EncodedConfirmationCode;

public interface ConfirmationCodeEncoder extends ConfirmationCodeMatcher
{
    /**
     * Encodes a confirmation code
     * @param confirmationCode confirmation code to be encoded
     * @return new {@code EncodedConfirmationCode}
     */
    EncodedConfirmationCode encode (ConfirmationCode confirmationCode);
}
