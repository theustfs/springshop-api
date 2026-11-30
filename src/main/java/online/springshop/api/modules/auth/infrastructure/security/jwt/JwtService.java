package online.springshop.api.modules.auth.infrastructure.security.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import online.springshop.api.configuration.AppProperties;
import online.springshop.api.modules.auth.domain.account.Role;
import online.springshop.api.modules.auth.domain.account.valueobject.Email;
import online.springshop.api.modules.auth.infrastructure.security.model.UserCredentials;
import online.springshop.api.modules.auth.infrastructure.security.exception.ExpiredAccessTokenException;
import online.springshop.api.modules.auth.infrastructure.security.exception.InvalidAccessTokenException;
import online.springshop.api.modules.auth.infrastructure.security.exception.MalformedAccessTokenException;
import online.springshop.api.modules.auth.infrastructure.security.model.AccessToken;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.sql.Date;
import java.time.Instant;
import java.util.UUID;

/**
 * Creates and validates signed access tokens for authentication.
 *
 * <p>The configured Base64 secret is used to sign tokens and verify their signatures. Tokens
 * are also required to contain the configured issuer.</p>
 */
@Component
@RequiredArgsConstructor
public class JwtService
{
    private final AppProperties appProperties;
    private SecretKey secretKey;
    private JwtParser parser;

    /** Decodes the configured signing key and prepares the issuer-checking JWT parser. */
    @PostConstruct
    protected void init ()
    {
        byte[] keyBytes = Decoders.BASE64.decode(appProperties.SECURITY().secretKey());

        secretKey = Keys.hmacShaKeyFor(keyBytes);

        parser = Jwts.parser()
            .requireIssuer(appProperties.SECURITY().tokenIssuer())
            .verifyWith(secretKey)
            .build();
    }

    /**
     * Parses and verifies a signed access token.
     *
     * @param token serialized JWT
     * @return verified claims
     * @throws ExpiredAccessTokenException if the token has expired
     * @throws MalformedAccessTokenException if the token cannot be parsed as a JWT
     * @throws InvalidAccessTokenException if signature or issuer validation fails
     */
    private Claims extractClaims (String token)
    {
        try
        {
            return parser.parseSignedClaims(token)
                .getPayload();
        }
        catch (ExpiredJwtException ex)
        {
            throw new ExpiredAccessTokenException("Access token has expired");
        }
        catch (MalformedJwtException ex)
        {
            throw new MalformedAccessTokenException("Access token is malformed");
        }
        catch (JwtException ex)
        {
            throw new InvalidAccessTokenException("Access token is invalid");
        }
    }

    /** Extracts the account UUID from the JWT subject. */
    private UUID extractAccountId (Claims claims)
    {
        try
        {
            return UUID.fromString(claims.getSubject());
        }
        catch (IllegalArgumentException ex)
        {
            throw new InvalidAccessTokenException("Access token subject is invalid");
        }
    }

    /** Extracts the account email claim as a trusted, previously validated email value. */
    private Email extractAccountEmail (Claims claims)
    {
        try
        {
            String email = claims.get("email", String.class);

            return Email.restore(email);
        }
        catch (RequiredTypeException | NullPointerException ex)
        {
            throw new InvalidAccessTokenException("Access token email is invalid");
        }
    }

    /** Extracts the role claim and resolves it to a known account role. */
    private Role extractRole (Claims claims)
    {
        try
        {
            String role = claims.get("role", String.class);

            return Role.valueOf(role);
        }
        catch (RequiredTypeException | IllegalArgumentException ex)
        {
            throw new InvalidAccessTokenException("Access token role is invalid");
        }
    }

    /**
     * Creates an HMAC-signed access token for an account.
     *
     * <p>The token subject is the account UUID. The account email and role are included as claims,
     * and its expiration is calculated from the configured access-token duration.</p>
     *
     * @param accountId account UUID to place in the subject
     * @param accountEmail account email claim
     * @param role account role claim
     * @return the generated access token
     */
    public AccessToken generateAccessToken (
        UUID accountId,
        Email accountEmail,
        Role role
    )
    {
        Instant expiresAt = Instant.now().plus(appProperties.SECURITY().accessTokenDuration());

        String token = Jwts.builder()
            .issuer(appProperties.SECURITY().tokenIssuer())
            .expiration(Date.from(expiresAt))
            .subject(accountId.toString())
            .claim("email", accountEmail.getValue())
            .claim("role", role.name())
            .signWith(secretKey)
            .compact();

        return new AccessToken(token);
    }

    /**
     * Validates an access token and extracts its account identity and role.
     *
     * @param accessToken token to validate
     * @return credentials represented by the verified token
     * @throws ExpiredAccessTokenException if the token has expired
     * @throws MalformedAccessTokenException if the token is malformed
     * @throws InvalidAccessTokenException if token validation or claim conversion fails
     */
    public UserCredentials extractUserCredentials (AccessToken accessToken)
    {
        Claims claims = extractClaims(accessToken.value());

        UUID accountId = extractAccountId(claims);
        Email email = extractAccountEmail(claims);
        Role role = extractRole(claims);

        return new UserCredentials(accountId, email, role);
    }
}
