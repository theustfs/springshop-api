package online.springshop.api.modules.auth.application.usecase;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.auth.application.exception.NoAccountVerificationPendingException;
import online.springshop.api.modules.auth.application.port.ConfirmationCodeEncoder;
import online.springshop.api.modules.auth.interfaces.rest.response.SessionTokens;
import online.springshop.api.modules.auth.application.port.AccountRepository;
import online.springshop.api.modules.auth.application.port.UserActionRepository;
import online.springshop.api.modules.auth.domain.account.Account;
import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.domain.useraction.UserAction;
import online.springshop.api.modules.auth.domain.useraction.exception.UserActionConfirmationError;
import online.springshop.api.modules.auth.application.exception.UserActionConfirmationFailedException;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ConfirmationCode;
import online.springshop.api.shared.result.Result;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VerifyAccountUseCase
{
    private final Clock appClock;
    private final AccountRepository accountRepository;
    private final UserActionRepository userActionRepository;
    private final GenerateSessionUseCase generateSessionUseCase;
    private final ConfirmationCodeEncoder confirmationCodeEncoder;

    /**
     * Verifies an account and creates a new session for it
     *
     * @param accountId account ID to be verified
     * @param confirmationCode confirmation code used to verify the account
     * @param deviceInfo information about the device that started this action
     */
    @Transactional(noRollbackFor = UserActionConfirmationFailedException.class)
    public SessionTokens verifyAccount (
        UUID accountId,
        String confirmationCode,
        DeviceInfo deviceInfo
    )
    {
        UserAction userAction = userActionRepository.findByAccountIdAndLock(accountId)
            .orElseThrow(() -> new NoAccountVerificationPendingException("Account does not have pending verification"));

        // impossible state, but needs to be checked :)
        Account account = accountRepository.findByIdAndLock(accountId)
            .orElseThrow(() -> new RuntimeException("Could not find account with id: " + accountId));

        ConfirmationCode code = ConfirmationCode.of(confirmationCode);

        Result<Void, UserActionConfirmationError> result = userAction.completeCurrentChallenge(code, confirmationCodeEncoder, appClock);
        userActionRepository.save(userAction);

        if (result.isFailure())
            throw new UserActionConfirmationFailedException(result.error().message(), result.error().code());

        account.verify(appClock);
        accountRepository.save(account);

        return generateSessionUseCase.generateSession(
            account.getId(),
            account.getEmail(),
            account.getRole(),
            deviceInfo
        );
    }
}
