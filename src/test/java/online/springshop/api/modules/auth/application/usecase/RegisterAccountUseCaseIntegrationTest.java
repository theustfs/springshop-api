package online.springshop.api.modules.auth.application.usecase;

import jakarta.persistence.EntityManager;
import online.springshop.api.modules.auth.application.port.AccountRepository;
import online.springshop.api.modules.auth.application.port.UserActionRepository;
import online.springshop.api.modules.auth.interfaces.rest.request.RegisterAccountRequest;
import online.springshop.api.modules.messaging.application.port.OutboxEventRepository;
import online.springshop.api.testsupport.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@DisplayName("Register account use case integration test")
class RegisterAccountUseCaseIntegrationTest extends AbstractIntegrationTest
{
    @MockitoSpyBean
    private AccountRepository accountRepository;
    @MockitoSpyBean

    private UserActionRepository userActionRepository;

    @MockitoSpyBean
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private RegisterAccountUseCase useCase;

    private static final RegisterAccountRequest REGISTER_ACCOUNT_REQUEST = new RegisterAccountRequest(
        "test@example.com",
        "password"
    );

    @Test
    @DisplayName("Should be transactional")
    void shouldBeTransactional ()
    {
        doThrow(RuntimeException.class)
            .when(outboxEventRepository).save(any());

        assertThrows(
            RuntimeException.class,
            () -> useCase.registerAccount(REGISTER_ACCOUNT_REQUEST)
        );

        verify(accountRepository)
            .save(any());
        verify(userActionRepository)
            .save(any());
        verify(outboxEventRepository)
            .save(any());

        assertEquals(0L, entityManager.createQuery("SELECT COUNT(ae) FROM AccountEntity ae").getSingleResult());
        assertEquals(0L, entityManager.createQuery("SELECT COUNT(uae) FROM UserActionEntity uae").getSingleResult());
        assertEquals(0L, entityManager.createQuery("SELECT COUNT(oee) FROM OutboxEventEntity oee").getSingleResult());
    }
}
