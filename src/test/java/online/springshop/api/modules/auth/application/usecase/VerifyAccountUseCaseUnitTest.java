package online.springshop.api.modules.auth.application.usecase;

import online.springshop.api.modules.auth.application.exception.NoAccountVerificationPendingException;
import online.springshop.api.modules.auth.application.exception.UserActionConfirmationFailedException;
import online.springshop.api.modules.auth.application.model.AccessToken;
import online.springshop.api.modules.auth.application.port.AccountRepository;
import online.springshop.api.modules.auth.application.port.ConfirmationCodeEncoder;
import online.springshop.api.modules.auth.application.port.UserActionRepository;
import online.springshop.api.modules.auth.domain.account.Account;
import online.springshop.api.modules.auth.domain.account.Role;
import online.springshop.api.modules.auth.domain.account.valueobject.Email;
import online.springshop.api.modules.auth.domain.session.policy.RefreshTokenPolicy;
import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.domain.session.valueobject.RefreshToken;
import online.springshop.api.modules.auth.domain.useraction.UserAction;
import online.springshop.api.modules.auth.domain.useraction.exception.UserActionConfirmationError;
import online.springshop.api.modules.auth.domain.useraction.policy.ConfirmationCodePolicy;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ConfirmationCode;
import online.springshop.api.modules.auth.interfaces.rest.response.SessionTokens;
import online.springshop.api.shared.result.Result;
import online.springshop.api.shared.result.ResultError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Verify account use case unit tests")
class VerifyAccountUseCaseUnitTest
{
    @Mock
    private Clock appClock;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserActionRepository userActionRepository;

    @Mock
    private GenerateSessionUseCase generateSessionUseCase;

    @Mock
    private ConfirmationCodeEncoder confirmationCodeEncoder;

    @InjectMocks
    private VerifyAccountUseCase useCase;

    private static final UUID ACCOUNT_ID = UUID.randomUUID();
    private static final Email EMAIL = Email.restore("test@example.com");
    private static final Role ROLE = Role.ADMIN;
    private static final String CONFIRMATION_CODE_STRING = "0".repeat(ConfirmationCodePolicy.LENGTH);
    private static final ConfirmationCode CONFIRMATION_CODE = ConfirmationCode.from(CONFIRMATION_CODE_STRING);
    private static final DeviceInfo DEVICE_INFO = new DeviceInfo("Firefox", "Browser", "Linux");

    @Test
    @DisplayName("Should throw exception when account does not have pending verification")
    void shouldThrowExceptionWhenAccountDoesNotHavePendingVerification ()
    {
        when(userActionRepository.findByAccountIdAndLock(ACCOUNT_ID))
            .thenReturn(Optional.empty());

        assertThrows(
            NoAccountVerificationPendingException.class,
            () -> useCase.verifyAccount(ACCOUNT_ID, CONFIRMATION_CODE_STRING, DEVICE_INFO)
        );

        verify(userActionRepository, times(1))
            .findByAccountIdAndLock(ACCOUNT_ID);

        verifyNoMoreInteractions(userActionRepository);
        verifyNoInteractions(accountRepository, generateSessionUseCase, confirmationCodeEncoder);
    }

    @Test
    @DisplayName("Should throw exception when user action is attached to an account that does not exist")
    void shouldThrowExceptionWhenUserActionIsAttachedToAnAccountThatDoesNotExist ()
    {
        UserAction userAction = mock(UserAction.class);

        when(userActionRepository.findByAccountIdAndLock(ACCOUNT_ID))
            .thenReturn(Optional.of(userAction));
        when(accountRepository.findByIdAndLock(ACCOUNT_ID))
            .thenReturn(Optional.empty());

        assertThrows(
            RuntimeException.class,
            () -> useCase.verifyAccount(ACCOUNT_ID, CONFIRMATION_CODE_STRING, DEVICE_INFO)
        );

        InOrder inOrder = inOrder(userActionRepository, accountRepository, userAction);

        inOrder.verify(userActionRepository, times(1))
            .findByAccountIdAndLock(ACCOUNT_ID);
        inOrder.verify(accountRepository, times(1))
            .findByIdAndLock(ACCOUNT_ID);

        verifyNoMoreInteractions(userActionRepository, accountRepository);
        verifyNoInteractions(userAction, generateSessionUseCase, confirmationCodeEncoder, userAction);
    }

    @Test
    @DisplayName("Should throw exception when user action confirmation fails")
    void shouldThrowExceptionWhenUserActionConfirmationFails ()
    {
        UserAction userAction = mock(UserAction.class);
        Account account = mock(Account.class);
        Result<Void, UserActionConfirmationError> result = Result.failure(new ResultError<>("Error", UserActionConfirmationError.CONFIRMATION_CODE_DOES_NOT_MATCH));

        when(userActionRepository.findByAccountIdAndLock(ACCOUNT_ID))
            .thenReturn(Optional.of(userAction));
        when(accountRepository.findByIdAndLock(ACCOUNT_ID))
            .thenReturn(Optional.of(account));
        when(userAction.completeCurrentChallenge(CONFIRMATION_CODE, confirmationCodeEncoder, appClock))
            .thenReturn(result);

        UserActionConfirmationFailedException exception = assertThrows(
            UserActionConfirmationFailedException.class,
            () -> useCase.verifyAccount(ACCOUNT_ID, CONFIRMATION_CODE_STRING, DEVICE_INFO)
        );

        assertEquals(result.error().message(), exception.getMessage());
        assertEquals(result.error().code(), exception.getError());

        InOrder inOrder = inOrder(userActionRepository, accountRepository, userAction);

        inOrder.verify(userActionRepository, times(1))
            .findByAccountIdAndLock(ACCOUNT_ID);
        inOrder.verify(accountRepository, times(1))
            .findByIdAndLock(ACCOUNT_ID);
        inOrder.verify(userAction, times(1))
            .completeCurrentChallenge(CONFIRMATION_CODE, confirmationCodeEncoder, appClock);
        inOrder.verify(userActionRepository, times(1))
            .save(userAction);

        verifyNoMoreInteractions(userActionRepository, accountRepository, userAction, account);
        verifyNoInteractions(generateSessionUseCase);
    }

    @Test
    @DisplayName("Should verify account when user action succeeds")
    void shouldVerifyAccountWhenUserActionSucceeds ()
    {
        UserAction userAction = mock(UserAction.class);
        Account account = mock(Account.class);
        SessionTokens expectedSessionTokens = new SessionTokens(
            new AccessToken("accessToken"),
            RefreshToken.from("a".repeat(RefreshTokenPolicy.LENGTH))
        );
        Result<Void, UserActionConfirmationError> result = Result.success();

        when(userActionRepository.findByAccountIdAndLock(ACCOUNT_ID))
            .thenReturn(Optional.of(userAction));
        when(accountRepository.findByIdAndLock(ACCOUNT_ID))
            .thenReturn(Optional.of(account));
        when(userAction.completeCurrentChallenge(CONFIRMATION_CODE, confirmationCodeEncoder, appClock))
            .thenReturn(result);
        when(account.getId())
            .thenReturn(ACCOUNT_ID);
        when(account.getEmail())
            .thenReturn(EMAIL);
        when(account.getRole())
            .thenReturn(ROLE);
        when(generateSessionUseCase.generateSession(ACCOUNT_ID, EMAIL, ROLE, DEVICE_INFO))
            .thenReturn(expectedSessionTokens);

        SessionTokens returnedSessionTokens =  useCase.verifyAccount(ACCOUNT_ID, CONFIRMATION_CODE_STRING, DEVICE_INFO);

        assertEquals(expectedSessionTokens.accessToken(), returnedSessionTokens.accessToken());
        assertEquals(expectedSessionTokens.refreshToken(), returnedSessionTokens.refreshToken());

        InOrder inOrder = inOrder(userActionRepository, accountRepository, generateSessionUseCase, userAction, account);

        inOrder.verify(userActionRepository, times(1))
            .findByAccountIdAndLock(ACCOUNT_ID);
        inOrder.verify(accountRepository, times(1))
            .findByIdAndLock(ACCOUNT_ID);
        inOrder.verify(userAction, times(1))
            .completeCurrentChallenge(CONFIRMATION_CODE, confirmationCodeEncoder, appClock);
        inOrder.verify(userActionRepository, times(1))
            .save(userAction);
        inOrder.verify(account, times(1))
            .verify(appClock);
        inOrder.verify(accountRepository, times(1))
            .save(account);
        inOrder.verify(generateSessionUseCase, times(1))
            .generateSession(ACCOUNT_ID, EMAIL, ROLE, DEVICE_INFO);

        verifyNoMoreInteractions(userActionRepository, accountRepository, generateSessionUseCase, userAction, account);
    }
}
