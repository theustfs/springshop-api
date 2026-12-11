package online.springshop.api.modules.auth.application.usecase;

import com.fasterxml.uuid.Generators;
import online.springshop.api.modules.auth.application.model.AccessToken;
import online.springshop.api.modules.auth.interfaces.rest.response.SessionTokens;
import online.springshop.api.modules.auth.application.port.AccessTokenService;
import online.springshop.api.modules.auth.application.port.RefreshTokenEncoder;
import online.springshop.api.modules.auth.application.port.RefreshTokenGenerator;
import online.springshop.api.modules.auth.application.port.SessionRepository;
import online.springshop.api.modules.auth.domain.account.Role;
import online.springshop.api.modules.auth.domain.account.valueobject.Email;
import online.springshop.api.modules.auth.domain.session.Session;
import online.springshop.api.modules.auth.domain.session.policy.RefreshTokenPolicy;
import online.springshop.api.modules.auth.domain.session.policy.SessionPolicy;
import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;
import online.springshop.api.modules.auth.domain.session.valueobject.RefreshToken;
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
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Generate session use case tests")
class GenerateSessionUseCaseUnitTest
{
    @Mock
    private Clock appClock;

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private AccessTokenService accessTokenService;

    @Mock
    private RefreshTokenEncoder refreshTokenEncoder;

    @Mock
    private RefreshTokenGenerator refreshTokenGenerator;

    @InjectMocks
    private GenerateSessionUseCase useCase;

    private final ArgumentCaptor<Session> sessionArgumentCaptor = ArgumentCaptor.forClass(Session.class);

    private static final Instant NOW = Instant.now();
    private static final UUID ACCOUNT_ID = Generators.timeBasedEpochGenerator().generate();
    private static final Email EMAIL = Email.restore("test@example.com");
    private static final Role ROLE = Role.USER;
    private static final DeviceInfo DEVICE_INFO = new DeviceInfo("Firefox", "Browser", "Linux");

    @Test
    @DisplayName("Should generate session")
    void shouldGenerateSession ()
    {
        AccessToken accessToken = new AccessToken("accessToken");
        RefreshToken refreshToken = RefreshToken.from("a".repeat(RefreshTokenPolicy.LENGTH));
        EncodedRefreshToken encodedRefreshToken = EncodedRefreshToken.from("encodedRefreshToken");

        Session expectedSession = Session.restore(
            encodedRefreshToken,
            ACCOUNT_ID,
            DEVICE_INFO,
            NOW,
            NOW.plus(SessionPolicy.SESSION_DURATION),
            null
        );
        SessionTokens expectedSessionTokens =  new SessionTokens(
            accessToken,
            refreshToken
        );

        when(appClock.instant()).thenReturn(NOW);
        when(accessTokenService.issue(ACCOUNT_ID, EMAIL, ROLE)).thenReturn(accessToken);
        when(refreshTokenGenerator.generate()).thenReturn(refreshToken);
        when(refreshTokenEncoder.encode(refreshToken)).thenReturn(encodedRefreshToken);

        SessionTokens returnedSessionTokens = useCase.generateSession(ACCOUNT_ID, EMAIL, ROLE, DEVICE_INFO);
        assertNotNull(returnedSessionTokens);

        InOrder inOrder = inOrder(accessTokenService, refreshTokenEncoder, refreshTokenGenerator, sessionRepository);

        inOrder.verify(accessTokenService, times(1))
            .issue(ACCOUNT_ID, EMAIL, ROLE);
        inOrder.verify(refreshTokenGenerator, times(1))
            .generate();
        inOrder.verify(refreshTokenEncoder, times(1))
            .encode(refreshToken);
        inOrder.verify(sessionRepository, times(1))
            .save(sessionArgumentCaptor.capture());

        Session savedSession = sessionArgumentCaptor.getValue();
        assertThat(savedSession)
            .usingRecursiveComparison()
            .isEqualTo(expectedSession);

        assertEquals(expectedSessionTokens.accessToken(), returnedSessionTokens.accessToken());
        assertEquals(expectedSessionTokens.refreshToken(), returnedSessionTokens.refreshToken());
    }
}
