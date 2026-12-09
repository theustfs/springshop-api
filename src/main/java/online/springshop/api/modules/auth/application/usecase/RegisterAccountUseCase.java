package online.springshop.api.modules.auth.application.usecase;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.auth.application.exception.EmailAlreadyRegisteredException;
import online.springshop.api.modules.auth.application.port.*;
import online.springshop.api.modules.auth.domain.account.Account;
import online.springshop.api.modules.auth.domain.account.valueobject.Email;
import online.springshop.api.modules.auth.domain.account.valueobject.EncodedPassword;
import online.springshop.api.modules.auth.domain.account.valueobject.Password;
import online.springshop.api.modules.auth.domain.useraction.ConfirmationChallenge;
import online.springshop.api.modules.auth.domain.useraction.UserAction;
import online.springshop.api.modules.auth.domain.useraction.policy.ConfirmationChallengePolicy;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ActionType;
import online.springshop.api.modules.auth.domain.useraction.valueobject.ConfirmationCode;
import online.springshop.api.modules.auth.interfaces.rest.request.RegisterAccountRequest;
import online.springshop.api.modules.auth.interfaces.rest.response.AccountRegistrationResponse;
import online.springshop.api.modules.messaging.application.model.OutboxEvent;
import online.springshop.api.modules.messaging.application.model.OutboxEventType;
import online.springshop.api.modules.messaging.application.port.OutboxEventRepository;
import online.springshop.api.shared.event.account.AccountRegisteredEvent;
import online.springshop.api.shared.idempotency.IdempotencyKey;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegisterAccountUseCase
{
    private final Clock appClock;
    private final ObjectMapper objectMapper;
    private final PasswordEncoder passwordEncoder;
    private final AccountRepository accountRepository;
    private final UserActionRepository userActionRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ConfirmationCodeEncoder confirmationCodeEncoder;
    private final ConfirmationCodeGenerator confirmationCodeGenerator;

    @Transactional
    public AccountRegistrationResponse registerAccount (RegisterAccountRequest request)
    {
        // register account
        Email email = Email.of(request.email());

        if (accountRepository.existsByEmail(email))
            throw new EmailAlreadyRegisteredException("Email already registered");

        EncodedPassword encodedPassword = passwordEncoder.encode(Password.of(request.password()));

        Account account = Account.of(email, encodedPassword, appClock);
        accountRepository.save(account);

        // save user action
        ConfirmationCode confirmationCode = confirmationCodeGenerator.generate();
        ConfirmationChallenge confirmationChallenge = ConfirmationChallenge.from(confirmationCodeEncoder.encode(confirmationCode));

        UserAction userAction = UserAction.from(
            account.getId(),
            ActionType.ACCOUNT_REGISTRATION,
            List.of(confirmationChallenge),
            appClock
        );

        userActionRepository.save(userAction);

        // save event to the outbox
        IdempotencyKey idempotencyKey = new IdempotencyKey(UUID.randomUUID());

        AccountRegisteredEvent event = new AccountRegisteredEvent(
            idempotencyKey,
            email.getValue(),
            confirmationCode.getValue(),
            ConfirmationChallengePolicy.DURATION
        );

        JsonNode payload = objectMapper.valueToTree(event);

        OutboxEvent outboxEvent = new OutboxEvent(
            idempotencyKey.value(),
            OutboxEventType.ACCOUNT_OPERATION,
            1,
            0,
            appClock.instant(),
            null,
            null,
            payload
        );

        outboxEventRepository.save(outboxEvent);

        return new AccountRegistrationResponse(account.getId());
    }
}
