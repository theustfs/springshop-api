# Springshop API — Project Overview

## Purpose

Springshop API is a portfolio e-commerce backend built with Spring Boot. The goal is to demonstrate a production-minded modular monolith: clear business boundaries, transactional consistency, secure APIs, asynchronous integration, automated tests, and a repeatable container deployment.

The repository is currently in its foundation stage. Runtime infrastructure, environment profiles, Testcontainers support, CI/CD workflows, deployment packaging, an initial deny-by-default web security boundary, and the authentication account domain model exist. Complete business workflows for authentication, catalog, inventory, cart, ordering, and payment have not been implemented yet.

## Technology stack

| Area | Technology |
| --- | --- |
| Runtime | Java 17, Spring Boot 3.5 |
| HTTP API | Spring MVC, Bean Validation |
| Security | Spring Security, JJWT, Bouncy Castle |
| Persistence | Spring Data JPA, PostgreSQL 16, Flyway |
| Cache and transient state | Redis 8 |
| Messaging | RabbitMQ 4.1, Spring AMQP |
| Templates | Thymeleaf for HTML email templates |
| Mapping | MapStruct and Lombok |
| API documentation | springdoc OpenAPI and Swagger UI |
| Testing | JUnit, Spring Boot Test, Testcontainers |
| Packaging and deployment | Maven, Docker, Docker Compose, GitHub Actions |

## Current repository structure

```text
.
├── .github/workflows/       CI and release deployment workflows
├── docs/                    Architecture and project documentation
├── src/main/java/           Production application code
├── src/main/resources/      Shared, development, and production configuration
├── src/test/java/           Tests and development-time Testcontainers launcher
├── src/test/resources/      Test profile configuration
├── Dockerfile               Multi-stage production image
├── docker-compose.yaml      PostgreSQL, Redis, RabbitMQ, and API deployment
└── pom.xml                  Maven dependencies and build plugins
```

The production source currently contains the application entry point, shared configuration, API-exception abstractions, shared action results, the authentication account, user-action, and session domain foundations, persistence adapters for account and user-action aggregates, and the beginning of the authentication module's security configuration. Future business code should continue to be grouped by feature rather than by technical type:

```text
online.springshop.api
├── configuration
├── modules
│   ├── auth
│   │   ├── application
│   │   ├── domain
│   │   │   ├── account
│   │   │   │   ├── Account
│   │   │   │   ├── Role
│   │   │   │   ├── exception
│   │   │   │   ├── policy
│   │   │   │   └── valueobject
│   │   │   ├── useraction
│   │   │   │   ├── UserAction
│   │   │   │   ├── ConfirmationChallenge
│   │   │   │   ├── abstraction
│   │   │   │   ├── exception
│   │   │   │   ├── policy
│   │   │   │   └── valueobject
│   │   │   └── session
│   │   │       ├── Session
│   │   │       ├── exception
│   │   │       ├── policy
│   │   │       └── valueobject
│   │   ├── infrastructure
│   │   │   ├─ persistence
│   │   │   │  ├─ entity
│   │   │   │  ├─ mapper
│   │   │   │  └─ repository
│   │   │   └─ security
│   │   │      ├─ configuration
│   │   │      │  └─ SpringSecurityConfiguration
│   │   │      ├─ converter
│   │   │      │  └─ BearerToAccessTokenConverter
│   │   │      ├─ filter
│   │   │      │  └─ JwtAuthenticationFilter
│   │   │      ├─ handler
│   │   │      │  ├─ AuthenticationEntryPointImpl
│   │   │      │  └─ AccessDeniedHandlerImpl
│   │   │      ├─ jwt
│   │   │      │  └─ JwtAuthenticationToken
│   │   │      └─ provider
│   │   │         └─ JwtAuthenticationProvider
│   │   └── interfaces
│   ├── messaging
│   │   ├── application
│   │   │   └── port
│   │   │       └── HtmlTemplateRenderer
│   │   │       └── usecase
│   │   │           ├── SendAccountRegistrationConfirmationMailUseCase
│   │   │           ├── SendAccountDeletionConfirmationMailUseCase
│   │   │           ├── SendAccountEmailUpdateStepOneConfirmationMailUseCase
│   │   │           ├── SendAccountEmailUpdateStepTwoConfirmationMailUseCase
│   │   │           └── SendAccountPasswordUpdateConfirmationMailUseCase
│   │   ├── domain
│   │   │   └── mail
│   │   │       ├── MailDelivery
│   │   │       ├── MailDeliveryId
│   │   │       ├── MailDeliveryStatus
│   │   │       ├── MailDeliveryUpdateResult
│   │   │       ├── MailProviderId
│   │   │       └── valueobject
│   │   │           ├── HtmlBody
│   │   │           ├── MailFrom
│   │   │           ├── MailMessage
│   │   │           ├── MailRecipient
│   │   │           └── MailSubject
│   │   ├── domain
│   │   │   └── event
│   │   │       ├── MessagingEvent
│   │   │       ├── MessagingEventStatus
│   │   │       └── exception
│   │   │           └── MessagingEventProcessingException
│   │   ├── infrastructure
│   │   │   └── persistence
│   │   │       ├── entity
│   │   │       ├── mapper
│   │   │       └── repository
│   │   ├── infrastructure
│   │   │   └── template
│   │   │       └── thymeleaf
│   │   │           ├── HtmlTemplateRendererThymeleafAdapter
│   │   │           └── configuration
│   │   │               └── ThymeleafConfiguration
│   │   └── interfaces
│   │       └── event
│   │           ├── listener
│   │           │   └── MessagingAccountEventListener
│   │           ├── dispatcher
│   │           │   └── AccountOperationEventDispatcher
│   │           └── handler
│   │               ├── AccountEventHandler
│   │               └── typed account event handlers
│   └── ...
└── shared
    ├── exception
    │   ├── ExceptionDetails
    │   └── GlobalExceptionHandler
    └── result
        ├── Result
        └── ResultError
```

Each feature owns its web contracts, use cases, domain model, persistence adapters, and messaging adapters. Cross-feature dependencies should go through explicit application contracts or events. Shared code should remain small and contain concepts that genuinely apply to multiple modules.

### Mail domain foundations

The messaging module defines immutable value objects for the content required to send an email. `MailMessage` groups a `MailSubject`, `MailFrom`, `MailRecipient`, and rendered `HtmlBody`, and rejects a null component even when constructed through its builder. The component value objects reject null and blank values. `MailFrom` and `MailRecipient` additionally apply a deliberately simple email-format check that requires a non-whitespace local part, an `@` separator, and a dotted non-whitespace domain; they do not attempt full RFC email-address validation.

The scalar mail value objects use their wrapped value for equality and hash codes. The messaging domain also defines `MailDelivery`, an aggregate that begins in `SUBMITTED` after an external mail provider accepts a message. Its internal `MailDeliveryId` is independent of the provider-assigned `MailProviderId`, and aggregate equality and hash codes use only the internal ID.

The messaging application boundary now includes a `MailSender` port for submitting a `MailMessage` with a stable `IdempotencyKey` and receiving the provider-assigned `MailProviderId`. `MailSenderResendAdapter` implements the port with Spring's `RestClient`: it maps the domain message to Resend's `from`, `to`, `subject`, and `html` request fields, sends the configured API key as authorization, forwards the idempotency key in the `Idempotency-Key` header, and maps the response UUID to `MailProviderId`. The adapter rejects null messages and idempotency keys before making a request and fails when Resend returns no response body. Resend's base URL and API key are supplied through validated application configuration rather than embedded in source.

The application boundary also defines `HtmlTemplateRenderer`, which accepts an implementation-specific template name and named variables and returns a domain `HtmlBody`. `HtmlTemplateRendererThymeleafAdapter` implements that port with a dedicated Spring `TemplateEngine`. Its classpath resolver loads UTF-8 HTML templates from `/templates/`, appends the `.html` suffix, and exposes the supplied variable map to Thymeleaf. Template lookup or rendering failures propagate as runtime failures from the rendering engine.

Five application use cases assemble and send confirmation messages for account registration, account deletion, the first and second steps of an email update, and password update. Each receives its typed account event, renders the matching template with a confirmation code and its expiration in minutes, builds a complete `MailMessage` using the configured sender address, submits it through `MailSender` with the event's idempotency key, and records a new `MailDelivery` using the injected application clock. RabbitMQ listener and dispatcher adapters route account events to typed handlers; handlers delegate to these use cases rather than composing mail themselves. The deletion event also carries the cancellation deadline as an `Instant`; the deletion use case formats it in UTC and supplies it to the template as `CANCELLATION_PERIOD`, where it is shown as the date through which deletion can be cancelled after confirmation.

The HTML email templates live under `src/main/resources/templates/email/`: `account-registration.html`, `account-deletion.html`, `account-email-update-step-one.html`, `account-email-update-step-two.html`, and `account-password-update.html`. They share Springshop branding and responsive, table-based email markup, and use Thymeleaf text substitutions for the confirmation code and expiration; the deletion template also displays the formatted cancellation deadline. The email-update steps distinguish confirmation of the existing address from verification of the new address. Unit tests cover the five use cases' template variables, message/sender inputs, provider idempotency key, and delivery persistence; handler tests verify event delegation.

`MailDeliveryStatus` represents `SUBMITTED`, `SENT`, `DELIVERY_DELAYED`, `DELIVERED`, `SUPPRESSED`, `BOUNCED`, and `FAILED`. Provider events may skip intermediate states, so a submitted delivery can move directly to an applicable outcome. `DELIVERED`, `SUPPRESSED`, `BOUNCED`, and `FAILED` are terminal and cannot be replaced by later status events. A delayed delivery may later become delivered, bounced, or failed.

The messaging REST interface exposes `POST /webhooks/resend` for Resend delivery events. It verifies the unchanged request body against the `svix-id`, `svix-timestamp`, and `svix-signature` headers using the configured Resend webhook secret before parsing or mapping the event. A failed signature check returns `401` and does not dispatch work. Valid events are mapped from Resend event types (`email.sent`, `email.delivered`, `email.delivery_delayed`, `email.failed`, `email.suppressed`, and `email.bounced`) to a provider ID, delivery status, and provider occurrence time, then submitted to `UpdateMailDeliveryStatusUseCase` on a bounded executor (3–5 threads, queue capacity 100). The endpoint returns `200` after submission; status-update processing may still be running when the response is sent. The security filter chain explicitly permits this webhook path while other unconfigured API requests remain denied. Development and production profiles read the secret from `RESEND_WEBHOOK_SECRET`; tests use a placeholder secret and mock verification. Controller tests cover rejection before dispatch and successful verification and dispatch.

The aggregate separately records local creation and status-change times from an injected `Clock` and the occurrence time reported by the provider. `updateStatus()` classifies an event as applied, stale, conflicting, duplicate, or an ignored regression. Older provider events, repeated statuses, equal-time conflicting statuses, and invalid regressions leave aggregate state unchanged. Restoration validates required identity, provider, status, and creation values and rejects a non-submitted state without a local status-change time or a local status change preceding creation.

Plain unit tests cover mail-delivery creation, restoration invariants, every permitted transition, forward state skips, delayed-delivery outcomes, stale and conflicting provider events, duplicate handling, terminal-state protection, local time invariants, and aggregate identity. A focused REST-client test verifies the Resend adapter's serialized request, authorization and idempotency headers, provider-ID response mapping, null-input rejection, and missing-body failure. A Spring-assisted renderer test verifies Thymeleaf variable substitution and missing-template failure against a classpath test template.

The messaging application port defines `MailDeliveryRepository` for saving and updating deliveries, finding them by internal or provider ID, acquiring pessimistic write locks through either lookup, and deleting them by either ID. Its JPA adapter maps between the domain aggregate and persistence entity. Delete queries use PostgreSQL `FOR UPDATE SKIP LOCKED`, allowing cleanup to skip rows currently locked by another transaction. Repository compliance tests cover save and update, found and missing lookups, both locking lookups, deletion by both IDs, and the `SKIP LOCKED` behavior. `UpdateMailDeliveryStatusUseCase` processes provider status updates in a transaction: it finds and pessimistically locks a delivery by its provider ID, delegates status ordering and transition handling to `MailDelivery.updateStatus()` with the application clock, then saves the aggregate. If no delivery exists for the provider ID, it throws `NoSuchElementException` and does not save. Unit tests cover successful update delegation and the missing-delivery failure. Provider webhook authentication and inbox deduplication are not yet implemented.

### Messaging event domain and persistence

`MessagingEvent` tracks a messaging event by its `IdempotencyKey`, with `CREATED`, `PROCESSING`, `PROCESSED`, and `FAILED` statuses. New events begin as `CREATED` with a creation time from an injected `Clock`. Status updates record the current clock time and enforce that it does not precede creation or the previous update; the domain currently does not constrain which status transitions are allowed. Events can be restored from persisted state.

The `MessagingEventRepository` port is backed by a Spring Data JPA adapter and a `messaging_events` table managed by Flyway. The adapter supports save and lookup, pessimistic write-lock lookup, and atomic claim using an insert that ignores an existing ID. Cleanup deletes a bounded batch of records created before a threshold and uses PostgreSQL `FOR UPDATE SKIP LOCKED` to skip rows held by other transactions. Repository compliance tests cover save/update, duplicate and concurrent claims, lookup, locking, and bounded threshold cleanup; a separate JPA repository test covers skipping a locked row during cleanup.

### Transactional outbox persistence

The messaging application defines an `OutboxEvent` model and an `OutboxEventRepository` port. Events carry an ID, type and version, occurrence time, JSON payload, publication time, attempt count, and last-error time. The infrastructure adapter maps this model to the `outbox_events` table, whose payload is stored as PostgreSQL `jsonb` and whose indexes support unpublished-event selection and published-event cleanup.

The repository can find and pessimistically lock an event by ID, fetch up to a requested batch of unpublished events, and delete up to a requested batch of published events older than a threshold. Batch selection and cleanup use PostgreSQL `FOR UPDATE SKIP LOCKED`, so work proceeds around rows held by other transactions. These locks last until the surrounding transaction completes. Repository compliance tests cover save/update, lookup and locking, batch filtering, bounded cleanup, and skipping locked rows for both selection and deletion.

The application-managed outbox poller runs on a schedule, selects a bounded batch with `FOR UPDATE SKIP LOCKED`, and delegates publication through an application port. The RabbitMQ adapter uses correlated publisher confirms and mandatory publishing; an event is considered published only after an ACK with no returned unroutable message. The outbox event ID is sent as the message ID and reused as the confirm correlation ID. A process can still stop after RabbitMQ accepts a message but before PostgreSQL records `published_at`, so delivery is at least once and consumers must be idempotent. The account registration use case does not yet persist an outbox event with the account, so atomic business-state and event persistence is not active in a workflow.

### Authentication domain foundations

The authentication module currently defines an `Account` aggregate for registered authentication identities and value objects for email addresses, raw passwords, and encoded passwords. A new account receives a time-based UUID, the `USER` role, its creation time from an injected `Clock`, and an unverified state. Trusted persisted accounts can be restored with their role, verification state, update time, and optional deletion-scheduling time, subject to timestamp and state invariants. Account identity and hash code are based on the account ID.

The aggregate supports email verification, deletion scheduling and cancellation, and updates to the email, encoded password, and authorization role. These mutations use an injected `Clock`, reject time moving backwards, and become no-ops when the requested state is already present. Only verified accounts may schedule deletion, and restored unverified accounts cannot carry a deletion schedule. Because that invariant makes an unverified account with a deletion schedule invalid, verification no longer needs a separate scheduled-deletion rejection path. Ordinary updates remain rejected while deletion is scheduled. The account aggregate does not validate confirmation challenges itself; future application services will coordinate completed user actions with the corresponding account mutation. Reauthentication and authorization remain application or infrastructure responsibilities.

The authentication application boundary defines a `PasswordEncoder` port over the domain `Password` and `EncodedPassword` value objects. `PasswordEncoderSpringSecurityAdapter` delegates encoding and matching to Spring Security's password encoder. `PasswordEncoderConfiguration` supplies an Argon2-backed `DelegatingPasswordEncoder` using the `argon2` identifier for newly encoded values, with Argon2 as the fallback matcher for values without an identifier. The compliance test verifies that encoding does not return the raw password and that matching accepts the original password and rejects a different one. No registration or sign-in workflow currently consumes this port.

The authentication domain also defines a `UserAction` aggregate for operations that require an ordered sequence of confirmation challenges. Each action receives its own time-based UUID, separately records the ID of the account that owns it, records an `ActionType`, and defensively copies its challenge list. The action ID is independent of the account ID, so an account can own distinct actions over time, including repeated actions of the same type. Persistence permits only one current action per account; a completed, cancelled, or terminally expired action must be deleted before another is created. New actions require at least one inactive challenge and activate the first challenge using an injected `Clock`. The first incomplete challenge is the current challenge. Completing it activates the next challenge, and completion becomes idempotent after every challenge has been completed. Restored actions require their persisted action and account IDs, non-empty trusted challenge state, and every incomplete challenge to carry an activation timestamp.

Each `ConfirmationChallenge` stores an encoded code, its consumed-attempt count, completion state, and expiration timestamp. A challenge is valid for 15 minutes and permits at most three comparisons. Expiration and attempt limits are checked before matching, while every performed comparison consumes an attempt whether it succeeds or fails. Expected failures—an expired challenge, an exhausted attempt limit, or a code mismatch—are returned as structured `Result` errors. `UserAction` maps challenge-level errors to user-action error codes and exposes `areAllChallengesCompleted()` for application workflows.

`ConfirmationCode` preserves leading zeroes by storing the raw numeric code as a string. Its `of()` factory validates untrusted submitted values and reports a stable `ConfirmationCodeError` through `InvalidConfirmationCodeException`; its `from()` factory validates values generated inside the API and uses standard argument exceptions when generator output is invalid. `EncodedConfirmationCode` wraps values produced by an external encoder. The domain depends only on `ConfirmationCodeMatcher`, a narrow matching abstraction, so encoding-library implementations remain outside the aggregate.

Persisted confirmation challenges use their database ID for equality. New challenges have no ID and use reference identity until persistence reconstructs them. `UserAction` equality and hash code use its own action ID rather than its owning account ID. Confirmation-code encoder and matcher adapters and complete application workflows for user actions have not yet been implemented.

The authentication persistence boundary consists of application-facing `AccountRepository` and `UserActionRepository` ports with Spring Data JPA adapters. The adapters map between framework-independent aggregates and persistence entities. Account persistence supports lookup by ID or normalized email. User-action persistence saves and restores the complete ordered challenge graph and supports lookup or deletion by action ID and account ID. Both repositories offer pessimistic write-locking lookups for concurrent mutation workflows. Application services own transaction boundaries so acquired locks remain active for the complete use case.

Flyway migration `V1__CREATE_ACCOUNTS_TABLE.sql` creates the `accounts` table, its unique email and role constraints, and partial indexes for account cleanup. Cleanup queries operate in bounded batches and use `FOR UPDATE SKIP LOCKED` so multiple workers can make progress without selecting the same rows. Thresholds are exclusive. Expired unverified accounts are deleted according to their creation time even when they also have a deletion schedule; unverified-account retention takes precedence over scheduled deletion.

Flyway migrations `V2__CREATE_USERS_ACTIONS_TABLE.sql` and `V3__CREATE_CONFIRMATION_CHALLENGES_TABLE.sql` persist user actions and their ordered confirmation challenges. A unique account constraint enforces at most one current action per account. Each challenge has a database-generated identifier and a non-negative, action-scoped order, while the unique `(user_action_id, challenge_order)` constraint prevents duplicate positions. Foreign keys cascade account deletion through user actions and confirmation challenges. The JPA model also cascades aggregate persistence and orphan removal.

Authentication sessions are persisted through the `SessionRepository` port and its Spring Data JPA adapter. The `sessions` table uses the encoded refresh token as its primary key and stores the account ID, device metadata, creation, expiration, and optional revocation timestamps. Flyway migration `V6__CREATE_SESSIONS_TABLE.sql` creates the table, an account lookup index, and a partial index for revoked sessions. The adapter supports saving and updating sessions, lookup by encoded refresh token, and listing sessions by account ID. Cleanup methods delete expired or revoked sessions in bounded batches with `FOR UPDATE SKIP LOCKED`; both use exclusive timestamp thresholds so concurrent cleanup workers can process different rows.

`Role` currently provides `USER`, `PRODUCT_MANAGER`, and `ADMIN` authorities. `Email` and `Password` validate untrusted values through their `of()` factories. Their `restore()` factories bypass normalization and validation and are reserved for trusted, previously validated data such as persisted values. `EncodedPassword` only wraps a value produced by an external password encoder; it does not encode or hash a password itself. Email and password rules are centralized in policy classes. Validation failures expose a human-readable exception message and a stable error enum so callers can react without parsing message text.

The session domain defines a `Session` aggregate containing an account ID, encoded refresh token, device information, creation time, expiration time, and optional revocation time. New sessions use an injected `Clock` and expire after the fixed 28-day `SessionPolicy.SESSION_DURATION`. Restored sessions preserve their timestamps and require expiration not to precede creation; a revocation time, when present, must be at or after creation and before expiration. `isRevoked()` reports whether a revocation time is recorded, while `isExpired(clock)` reports true at or after the expiration time. Callers can handle those states independently. Calling `revoke()` again replaces the recorded revocation time. Session equality and hash code use the encoded refresh token as the session identity, so lifecycle changes do not change its hash code.

`RefreshToken` wraps a raw token and requires a non-blank value of exactly 32 Java string characters. Its `of()` factory reports invalid untrusted values with `InvalidRefreshTokenException`; `from()` applies the same validation to trusted input and throws standard argument exceptions. `EncodedRefreshToken` rejects null or blank values and compares by wrapped value; encoding itself is outside this value object. `DeviceInfo` stores the agent name, layout engine, and operating system.

The authentication application boundary defines `RefreshTokenGenerator` and `RefreshTokenEncoder` ports. `RefreshTokenGeneratorSecureRandomAdapter` implements token generation with `SecureRandom`, selecting 32 characters from the upper- and lower-case English alphabet and decimal digits, then wrapping the result as a validated `RefreshToken`. `RefreshTokenEncoderShaDigestAdapter` implements encoding with SHA-256 over the UTF-8 raw token and stores the URL-safe Base64 digest in `EncodedRefreshToken`. Its `matches()` method re-encodes the raw token and compares the resulting UTF-8 bytes with `MessageDigest.isEqual`. Compliance tests verify that generation returns a token, that encoding returns a non-empty value, and that matching succeeds for the same token and fails for a different token.

The authentication application port `UserAgentAnalyzer` converts a client-supplied user-agent string into the session domain's `DeviceInfo` value. `UserAgentAnalyzerYauaaAdapter` implements the port with YAUAA 8.1.1 and requests only the agent name, layout-engine class, and operating-system name. Those values populate `DeviceInfo.agentName`, `DeviceInfo.layoutEngine`, and `DeviceInfo.operatingSystem`, respectively. The adapter does not retain or persist the original header; session persistence stores the resulting device metadata. The port keeps the parsing library out of application and domain code. Its compliance test uses an Android Chrome user-agent and checks the three extracted values (`Chrome`, `Browser`, and `Android`).

### Shared action results

`shared.result` provides a framework-independent result contract for application actions. `Result<T, V>` represents either a successful value of type `T` or a non-null `ResultError<V>`. Successful values must be non-null; actions that produce no value use the no-argument `Result.success()` factory and receive a `Result<Void, V>`. The error contains a human-readable message and a stable code whose type must be an enum. Callers create failed outcomes through `Result.failure(error)` and can distinguish outcomes with `isSuccess()` or `isFailure()`.

### API exception responses

`shared.exception` provides the common JSON error contract for exceptions raised while Spring MVC processes a request. `GlobalExceptionHandler` maps each supported exception through a dedicated handler returning `ResponseEntity<ExceptionDetails>`. It covers account verification and update failures, invalid confirmation codes, user-action completion failures, request-body and parameter errors, validation failures, missing resources, unsupported methods or media types, database integrity conflicts, bad credentials and unexpected exceptions.

`ExceptionDetails` contains a client-safe title and message, the numeric HTTP status, and the request URI as `instance`. Its immutable `properties` map supports exception-specific details; entries are serialized as top-level JSON fields. Validation handlers use this mechanism to expose an `errors` object while the generic server-error response does not expose the original exception message or type.

Authentication and authorization failures raised by the Spring Security filter chain occur before controller advice and remain the responsibility of configured security entry points and access-denied handlers.

## Current security boundary

`SpringSecurityConfiguration` defines a stateless HTTP security filter chain with CSRF disabled. It permits the Swagger UI, OpenAPI document, Actuator endpoints, and webhook paths; every other request is denied by default. `JwtAuthenticationFilter` uses `BearerToAccessTokenConverter` to read a non-empty Bearer token from the `Authorization` header and delegates verification to `JwtAuthenticationProvider`, which extracts the account UUID, email, and role from a verified access token and stores them in the security context. Requests with no Bearer token continue through the chain, while invalid supplied tokens are rejected. The current authorization rule still denies every non-permitted request, including one with a valid token; protected API routes have not yet been enabled. The Resend webhook separately authenticates provider requests through Svix signature verification in its controller.

Security failures use JSON responses built with the shared `ExceptionDetails` contract. `AuthenticationEntryPointImpl` returns `401 Unauthorized`, including the access-token error message for token failures and a generic authentication-required message otherwise. `AccessDeniedHandlerImpl` returns `403 Forbidden` with a generic permission-denied message. Both include the request URI as `instance` and do not expose exception internals.

`JwtService` provides the access-token operations for the authentication module. It creates signed JWTs containing the configured issuer, an expiration derived from the configured access-token duration, the account UUID as the subject, and the account email and role as claims. Its signing key is decoded from the configured Base64 secret, and tokens are parsed only when their signature is valid and issuer matches the configured issuer. Credential extraction validates the subject UUID, email claim, and role claim and returns them as `UserCredentials`. Expired, malformed, and otherwise invalid tokens are reported through distinct access-token exceptions. `AccessToken` is an immutable wrapper that rejects null or blank token strings. The issuer, duration, and signing secret are supplied through application configuration; production reads the secret from `SECURITY_SECRET_KEY`.

The API documentation remains disabled by default and is enabled by the development profile. Health, liveness, and readiness probes are publicly accessible so container and load-balancer checks can run without credentials; the production profile limits Actuator exposure to health endpoints only.

## Runtime dependencies

```text
Client / Load Balancer
          |
          v
   Springshop API
      |    |    \
      v    v     v
 PostgreSQL Redis RabbitMQ
```

- PostgreSQL is the source of truth for durable business state.
- Redis is intended for cache and short-lived state, not authoritative business data.
- RabbitMQ carries asynchronous integration events and background work.
- Flyway owns database schema evolution. Hibernate schema generation is disabled.

The application-managed publisher and poller are implemented with broker confirms and unroutable-message returns. No business workflow currently writes events to the outbox, so business state and event persistence are not yet atomic in an active workflow. When a workflow is connected, it must write both in the same PostgreSQL transaction; consumers must remain idempotent because delivery is at least once. Bounded retries and dead-letter handling for permanently failing outbox records remain future work. Introducing CDC tooling such as Debezium should require a documented operational need and an architecture decision.

RabbitMQ event idempotency is persisted in PostgreSQL through the `MessagingEventRepository` port. A messaging event is identified by its `IdempotencyKey` and stored with one of the `CREATED`, `PROCESSING`, `PROCESSED`, or `FAILED` statuses. The JPA adapter claims a key with an insert that ignores an existing ID, supports pessimistic row locking, and removes old records in bounded batches while skipping locked rows. Redis remains configured for cache and short-lived state; it is not the messaging event idempotency store.

`MessagingAccountEventListener` consumes account events from the messaging account queue. It locks and checks the event's idempotency key before processing: existing events in any status other than `FAILED` are ignored, while new events are claimed in a separate `REQUIRES_NEW` transaction. The listener marks an event `PROCESSING`, dispatches it to the handler registered for its exact event class, and records `PROCESSED` on success. On processing failure it records `FAILED` and throws `MessagingEventProcessingException`; the listener transaction is configured not to roll back that failure record. `AccountOperationEventDispatcher` rejects duplicate handler registrations and fails explicitly when an event type has no handler. The five typed handlers delegate to the matching account confirmation mail use case.

Rabbit message recovery sends retryable failures to the retry queue with a bounded retry-count header and routes exhausted or terminal failures to the dead-letter exchange. Malformed retry-count headers are treated as exhausted to avoid an unbounded retry loop. The listener, dispatcher, handler delegation, and recoverer have unit coverage; a RabbitMQ integration test verifies that an event reaches the listener while stubbing the listener method so its processing body does not run.

## Application profiles

### Default

`application.yaml` contains safe shared defaults:

- Open Session in View is disabled.
- Hibernate does not create or update the schema.
- Flyway validates migrations.
- OpenAPI and Swagger UI are disabled unless explicitly enabled.

### Development

The `dev` profile enables verbose SQL logging, detailed Actuator information, and Swagger UI at `http://localhost:8080/docs`.

Development infrastructure is started through the test classpath so Testcontainers does not enter the production artifact:

```shell
./mvnw spring-boot:test-run "-Dspring-boot.run.profiles=dev"
```

This launches PostgreSQL, Redis, and RabbitMQ automatically. Docker must be running.

### Test

The `test` profile is used by the shared test base classes. Testcontainers supplies real PostgreSQL, Redis, and RabbitMQ instances where integration behavior is required.

### Production

The `prod` profile applies conservative Tomcat limits for a small EC2 instance, graceful shutdown, response compression, safe error responses, restricted Actuator exposure, and a readiness group covering PostgreSQL, Redis, and RabbitMQ.

The API container health check calls:

```text
/actuator/health/readiness
```

Production should run behind an ALB or trusted reverse proxy. Port 8080 should not be publicly accessible except through that proxy.

## Configuration and secrets

- Local and production values are supplied through environment variables.
- `.env.example` documents the variables expected by Docker Compose.
- `.env` is intentionally ignored and must never be committed.
- Production releases should use a specific image version or immutable digest. `latest` may be published as a convenience alias, but should not be the production deployment reference.
- New configuration groups should use validated `@ConfigurationProperties` classes rather than scattered `@Value` fields.

## Testing strategy

Use the smallest test scope that proves the behavior:

1. Plain unit tests for domain rules and application logic.
2. Spring-assisted unit tests only for configuration binding or framework integration.
3. JPA or Redis slice tests for persistence adapters.
4. Full integration tests for cross-layer workflows and infrastructure boundaries.

The repository provides reusable test bases under `src/test/java/online/springshop/api/testsupport`. Plain unit tests currently cover shared result contracts; mail content value objects and mail-delivery lifecycle behavior; authentication value objects; account creation, restoration, lifecycle mutations, update restrictions, time invariants, identity semantics, and domain-to-entity mapping; user-action creation, restoration, sequential challenge completion, activation, expiration, attempt limits, structured errors, identity semantics, and persistence mapping; password encoder compliance (encoded output differs from raw input and matching succeeds or fails for the appropriate password); messaging listener idempotency and status transitions; event dispatch and handler delegation; and Rabbit message recovery. The YAUAA adapter compliance test checks extraction of the configured agent, layout-engine, and operating-system fields from a representative user-agent string. PostgreSQL-backed JPA tests cover account persistence, lookup, existence checks, pessimistic locking, bounded cleanup, lock retention, and skip-locked cleanup behavior. They also cover user-action creation and update, ordered challenge persistence, lookup and deletion by action or account, pessimistic locking, the one-current-action constraint, and database cascade behavior. Session JPA compliance tests cover persistence and update, lookup by token and account, expired and revoked session cleanup, bounded batches, row-lock retention, and skip-locked deletion behavior. A RabbitMQ integration test verifies queue delivery to the account event listener without executing its processing body. Full authentication workflow tests remain future work.

Run the complete verification suite with:

```shell
./mvnw clean verify
```

Integration tests require Docker.

## Build and deployment

The Dockerfile builds the application in one stage and runs it as an unprivileged user in a smaller JRE image. JVM heap percentages are container-aware, and the runtime image includes `curl` for the readiness probe.

Docker Compose runs the API and its three infrastructure services with persistent named volumes and dependency health checks. The release workflow builds and pushes AMD64 and ARM64 images when a GitHub release is published, then updates the EC2 deployment through SSH.

Target deployment behavior is:

1. Build and test once in CI.
2. Publish a release tag and record its digest.
3. Deploy that exact version.
4. Wait for the application readiness check.
5. Roll back to the previously known-good version if readiness fails.

## Current gaps and near-term roadmap

1. Add an application context smoke test.
2. Continue the authentication vertical slice beyond the account and user-action domain and persistence foundations by establishing application workflows and interface boundaries, then add confirmation-code encoder and matcher adapters.
3. Add authentication and authorization workflows, enable explicitly authorized protected routes, and add security and token lifecycle tests.
5. Complete the transactional outbox by writing events with business changes and publishing them with confirms and bounded retries.
6. Make release deployment pass the immutable release tag or digest to Compose and verify readiness.
7. Add dependency scanning, container scanning, SBOM generation, and structured production logging.
8. Document database backup and restore procedures.

Architecture described as future or target state in this document is not necessarily implemented. Source code and executable tests remain the authoritative record of current behavior.
