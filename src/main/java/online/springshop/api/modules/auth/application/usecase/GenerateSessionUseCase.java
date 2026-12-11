package online.springshop.api.modules.auth.application.usecase;

import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.auth.interfaces.rest.response.SessionTokens;
import online.springshop.api.modules.auth.application.port.AccessTokenService;
import online.springshop.api.modules.auth.application.port.RefreshTokenEncoder;
import online.springshop.api.modules.auth.application.port.RefreshTokenGenerator;
import online.springshop.api.modules.auth.application.port.SessionRepository;
import online.springshop.api.modules.auth.domain.account.Role;
import online.springshop.api.modules.auth.domain.account.valueobject.Email;
import online.springshop.api.modules.auth.domain.session.Session;
import online.springshop.api.modules.auth.domain.session.valueobject.DeviceInfo;
import online.springshop.api.modules.auth.domain.session.valueobject.EncodedRefreshToken;
import online.springshop.api.modules.auth.domain.session.valueobject.RefreshToken;
import online.springshop.api.modules.auth.application.model.AccessToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GenerateSessionUseCase
{
    private final Clock appClock;
    private final SessionRepository sessionRepository;
    private final AccessTokenService accessTokenService;
    private final RefreshTokenEncoder refreshTokenEncoder;
    private final RefreshTokenGenerator refreshTokenGenerator;

    @Transactional
    public SessionTokens generateSession (
        UUID accountId,
        Email email,
        Role role,
        DeviceInfo deviceInfo
    )
    {
        AccessToken accessToken = accessTokenService.issue(accountId, email, role);

        RefreshToken refreshToken = refreshTokenGenerator.generate();
        EncodedRefreshToken encodedRefreshToken = refreshTokenEncoder.encode(refreshToken);

        Session session = Session.from(encodedRefreshToken, accountId, deviceInfo, appClock);
        sessionRepository.save(session);

        return new SessionTokens(
            accessToken,
            refreshToken
        );
    }
}
