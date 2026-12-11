package online.springshop.api.modules.auth.application.usecase;

import online.springshop.api.modules.auth.application.exception.UserActionConfirmationFailedException;
import online.springshop.api.modules.auth.application.port.AccountRepository;
import online.springshop.api.modules.auth.application.port.UserActionRepository;
import online.springshop.api.modules.auth.domain.account.Account;
import online.springshop.api.modules.auth.domain.account.Role;
import online.springshop.api.modules.auth.domain.account.valueobject.Email;
import online.springshop.api.modules.auth.domain.account.valueobject.EncodedPassword;
import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.domain.useraction.ConfirmationChallenge;
import online.springshop.api.modules.auth.domain.useraction.UserAction;
import online.springshop.api.modules.auth.domain.useraction.policy.ConfirmationCodePolicy;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ActionType;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ConfirmationCode;
import online.springshop.api.modules.auth.domain.useraction.valueobject.EncodedConfirmationCode;
import online.springshop.api.testsupport.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Verify account use case integration tests")
class VerifyAccountUseCaseIntegrationTest extends AbstractIntegrationTest
{
    @MockitoSpyBean
    private AccountRepository accountRepository;

    @MockitoSpyBean
    private UserActionRepository userActionRepository;

    @Autowired
    private VerifyAccountUseCase useCase;

    private static final Instant NOW = Instant.now();
    private static final UUID ACCOUNT_ID = UUID.randomUUID();
    private static final Email EMAIL = Email.restore("test@example.com");
    private static final Role ROLE = Role.ADMIN;
    private static final String CONFIRMATION_CODE_STRING = "0".repeat(ConfirmationCodePolicy.LENGTH);
    private static final String WRONG_CONFIRMATION_CODE_STRING = "9".repeat(ConfirmationCodePolicy.LENGTH);
    private static final ConfirmationCode CONFIRMATION_CODE = ConfirmationCode.from(CONFIRMATION_CODE_STRING);
    private static final DeviceInfo DEVICE_INFO = new DeviceInfo("Firefox", "Browser", "Linux");

    private static final UserAction USER_ACTION_BEFORE = UserAction.from(
        ACCOUNT_ID,
        ActionType.ACCOUNT_REGISTRATION,
        List.of(
            ConfirmationChallenge.from(EncodedConfirmationCode.from("encodedConfirmationCode"))
        ),
        Clock.fixed(NOW, ZoneOffset.UTC)
    );

    private static final Account ACCOUNT = Account.restore(
        ACCOUNT_ID,
        EMAIL,
        EncodedPassword.from("encodedPassword"),
        ROLE,
        NOW,
        null,
        null,
        false
    );

    @Test
    @DisplayName("Should not rollback for UserActionConfirmationFailedException")
    void shouldNotRollbackForUserActionConfirmationFailedException ()
    {
        accountRepository.save(ACCOUNT);
        userActionRepository.save(USER_ACTION_BEFORE);

        assertThrows(
            UserActionConfirmationFailedException.class,
            () -> useCase.verifyAccount(ACCOUNT_ID, WRONG_CONFIRMATION_CODE_STRING, DEVICE_INFO)
        );

        UserAction userActionAfter = userActionRepository.findById(USER_ACTION_BEFORE.getId()).orElseThrow();

        assertTrue(userActionAfter.getChallenges().get(0).getAttempts() > USER_ACTION_BEFORE.getChallenges().get(0).getAttempts());
    }
}
