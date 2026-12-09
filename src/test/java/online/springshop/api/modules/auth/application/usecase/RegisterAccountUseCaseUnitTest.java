package online.springshop.api.modules.auth.application.usecase;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import online.springshop.api.modules.auth.application.exception.EmailAlreadyRegisteredException;
import online.springshop.api.modules.auth.application.port.*;
import online.springshop.api.modules.auth.domain.account.Account;
import online.springshop.api.modules.auth.domain.account.valueobject.Email;
import online.springshop.api.modules.auth.domain.account.valueobject.EncodedPassword;
import online.springshop.api.modules.auth.domain.account.valueobject.Password;
import online.springshop.api.modules.auth.domain.useraction.ConfirmationChallenge;
import online.springshop.api.modules.auth.domain.useraction.UserAction;
import online.springshop.api.modules.auth.domain.useraction.policy.ConfirmationChallengePolicy;
import online.springshop.api.modules.auth.domain.useraction.policy.ConfirmationCodePolicy;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ActionType;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ConfirmationCode;
import online.springshop.api.modules.auth.domain.useraction.valueobject.EncodedConfirmationCode;
import online.springshop.api.modules.auth.interfaces.rest.request.RegisterAccountRequest;
import online.springshop.api.modules.auth.interfaces.rest.response.AccountRegistrationResponse;
import online.springshop.api.modules.messaging.application.model.OutboxEvent;
import online.springshop.api.modules.messaging.application.model.OutboxEventType;
import online.springshop.api.modules.messaging.application.port.OutboxEventRepository;
import online.springshop.api.shared.event.account.AccountRegisteredEvent;
import online.springshop.api.shared.idempotency.IdempotencyKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Register account use case unit tests")
class RegisterAccountUseCaseUnitTest
{
    @Mock
    private Clock appClock;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserActionRepository userActionRepository;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private ConfirmationCodeEncoder confirmationCodeEncoder;

    @Mock
    private ConfirmationCodeGenerator confirmationCodeGenerator;

    @InjectMocks
    private RegisterAccountUseCase useCase;

    private final ArgumentCaptor<Account> accountArgumentCaptor = ArgumentCaptor.forClass(Account.class);

    private final ArgumentCaptor<UserAction> userActionArgumentCaptor = ArgumentCaptor.forClass(UserAction.class);

    private final ArgumentCaptor<AccountRegisteredEvent> accountRegisteredEventArgumentCaptor = ArgumentCaptor.forClass(AccountRegisteredEvent.class);

    private final ArgumentCaptor<OutboxEvent> outboxEventArgumentCaptor = ArgumentCaptor.forClass(OutboxEvent.class);

    private static final Instant NOW = Instant.now();

    private static final RegisterAccountRequest REGISTER_ACCOUNT_REQUEST = new RegisterAccountRequest(
        "test@example.com",
        "password"
    );

    @Test
    @DisplayName("Should fail when email is already registered")
    void registerAccountFailsWhenEmailIsAlreadyRegistered ()
    {
        Email email = Email.restore(REGISTER_ACCOUNT_REQUEST.email());

        when(accountRepository.existsByEmail(email)).thenReturn(true);

        assertThrows(
            EmailAlreadyRegisteredException.class,
            () -> useCase.registerAccount(REGISTER_ACCOUNT_REQUEST)
        );

        verify(accountRepository, times(1))
            .existsByEmail(email);
        verifyNoMoreInteractions(accountRepository);

        verifyNoInteractions(
            appClock, objectMapper, passwordEncoder, userActionRepository,
            outboxEventRepository, confirmationCodeEncoder, confirmationCodeGenerator
        );
    }

    @Test
    @DisplayName("Should register account")
    void shouldRegisterAccount ()
    {
        when(appClock.instant()).thenReturn(NOW);

        Email email = Email.restore(REGISTER_ACCOUNT_REQUEST.email());
        Password password = Password.restore(REGISTER_ACCOUNT_REQUEST.password());
        EncodedPassword encodedPassword = EncodedPassword.from("EncodedPassword");
        Account expectedAccount = Account.of(email, encodedPassword, appClock);

        ConfirmationCode confirmationCode = ConfirmationCode.from("1".repeat(ConfirmationCodePolicy.LENGTH));
        EncodedConfirmationCode encodedConfirmationCode = EncodedConfirmationCode.from("EncodedConfirmationCode");
        ConfirmationChallenge confirmationChallenge = ConfirmationChallenge.from(encodedConfirmationCode);

        IdempotencyKey idempotencyKey = new IdempotencyKey(UUID.randomUUID());
        AccountRegisteredEvent event = new AccountRegisteredEvent(
            idempotencyKey,
            email.getValue(),
            confirmationCode.getValue(),
            ConfirmationChallengePolicy.DURATION
        );
        JsonNode payload = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .valueToTree(event);

        when(accountRepository.existsByEmail(email)).thenReturn(false);
        when(passwordEncoder.encode(password)).thenReturn(encodedPassword);

        when(confirmationCodeGenerator.generate()).thenReturn(confirmationCode);
        when(confirmationCodeEncoder.encode(confirmationCode)).thenReturn(encodedConfirmationCode);

        when(objectMapper.valueToTree(any())).thenReturn(payload);

        AccountRegistrationResponse response = useCase.registerAccount(REGISTER_ACCOUNT_REQUEST);

        InOrder inOrder = inOrder(
            accountRepository, passwordEncoder, confirmationCodeGenerator, confirmationCodeEncoder,
            userActionRepository, objectMapper, outboxEventRepository
        );

        inOrder.verify(accountRepository, times(1))
            .existsByEmail(email);
        inOrder.verify(passwordEncoder, times(1))
            .encode(password);
        inOrder.verify(accountRepository, times(1))
            .save(accountArgumentCaptor.capture());

        Account savedAccount = accountArgumentCaptor.getValue();
        assertThat(savedAccount)
            .usingRecursiveComparison()
            .ignoringFields("id")
            .isEqualTo(expectedAccount);

        assertEquals(savedAccount.getId(), response.accountId());

        UserAction expectedUserAction = UserAction.from(
            savedAccount.getId(),
            ActionType.ACCOUNT_REGISTRATION,
            List.of(confirmationChallenge),
            appClock
        );

        inOrder.verify(confirmationCodeGenerator, times(1))
            .generate();
        inOrder.verify(confirmationCodeEncoder, times(1))
            .encode(confirmationCode);
        inOrder.verify(userActionRepository, times(1))
            .save(userActionArgumentCaptor.capture());

        UserAction savedUserAction = userActionArgumentCaptor.getValue();
        assertThat(savedUserAction)
            .usingRecursiveComparison()
            .ignoringFields("id", "challenges")
            .isEqualTo(expectedUserAction);

        inOrder.verify(objectMapper, times(1))
            .valueToTree(accountRegisteredEventArgumentCaptor.capture());

        AccountRegisteredEvent mappedAccountRegisteredEvent = accountRegisteredEventArgumentCaptor.getValue();
        assertThat(mappedAccountRegisteredEvent)
            .usingRecursiveComparison()
            .ignoringFields("idempotencyKey")
            .isEqualTo(event);

        OutboxEvent expectedOutboxEvent = new OutboxEvent(
            mappedAccountRegisteredEvent.getIdempotencyKey().value(),
            OutboxEventType.ACCOUNT_OPERATION,
            1,
            0,
            appClock.instant(),
            null,
            null,
            payload
        );

        inOrder.verify(outboxEventRepository, times(1))
            .save(outboxEventArgumentCaptor.capture());

        OutboxEvent savedOutboxEvent = outboxEventArgumentCaptor.getValue();
        assertThat(savedOutboxEvent)
            .usingRecursiveComparison()
            .isEqualTo(expectedOutboxEvent);
    }
}
