package online.springshop.api.modules.messaging.interfaces.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.svix.Webhook;
import com.svix.exceptions.WebhookVerificationException;
import online.springshop.api.modules.auth.infrastructure.security.configuration.SpringSecurityConfiguration;
import online.springshop.api.modules.messaging.application.model.MailDeliveryStatusUpdateEvent;
import online.springshop.api.modules.messaging.application.usecase.UpdateMailDeliveryStatusUseCase;
import online.springshop.api.modules.messaging.domain.mail.MailDeliveryStatus;
import online.springshop.api.modules.messaging.domain.mail.MailProviderId;
import online.springshop.api.modules.messaging.interfaces.rest.configuration.WebHookConfiguration;
import online.springshop.api.modules.messaging.interfaces.rest.mapper.ResendEventMapper;
import online.springshop.api.modules.messaging.interfaces.rest.request.ResendEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.concurrent.ExecutorService;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ResendWebHook.class)
@DisplayName("Resend web hook tests")
@Import({
    WebHookConfiguration.class,
    SpringSecurityConfiguration.class
})
class ResendWebHookTest
{
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoSpyBean
    private ExecutorService webhookExecutor;

    @MockitoBean
    private ResendEventMapper eventMapper;

    @MockitoBean
    private Webhook resendWebhookVerifier;

    @MockitoBean
    private UpdateMailDeliveryStatusUseCase updateMailDeliveryStatusUseCase;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Should fail when the signature does not match")
    void shouldFailWhenSignatureMismatch () throws Exception
    {
        String payload = "{\"type\":\"email.sent\",\"created_at\":\"2026-11-27T18:57:57.195666742Z\",\"data\":{\"email_id\":\"4da1fa6b-4c62-43b6-bea6-0ddb534e4089\"}}";

        HttpHeaders headers = new HttpHeaders();
        headers.add("svix-id", "");
        headers.add("svix-timestamp", "");
        headers.add("svix-signature", "");

        doThrow(WebhookVerificationException.class)
            .when(resendWebhookVerifier).verify(payload, headers);

        mockMvc.perform(
            post("/webhooks/resend")
                .header("svix-id", "")
                .header("svix-timestamp", "")
                .header("svix-signature", "")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload)
        ).andExpect(status().isUnauthorized());

        verify(resendWebhookVerifier, times(1)).verify(payload, headers);
        verifyNoInteractions(webhookExecutor, updateMailDeliveryStatusUseCase, eventMapper);
    }

    @Test
    @DisplayName("Should call update mail delivery status use case on success")
    void shouldCallUpdateMailDeliveryStatusUseCaseOnSuccess () throws Exception
    {
        String payload = "{\"type\":\"email.sent\",\"created_at\":\"2026-11-27T18:57:57.195666742Z\",\"data\":{\"email_id\":\"4da1fa6b-4c62-43b6-bea6-0ddb534e4089\"}}";
        ResendEvent resendEvent = objectMapper.readValue(payload, ResendEvent.class);

        MailDeliveryStatusUpdateEvent statusUpdateEvent = new MailDeliveryStatusUpdateEvent(
            new MailProviderId(resendEvent.data().emailId()),
            MailDeliveryStatus.SENT,
            resendEvent.createdAt()
        );

        HttpHeaders headers = new HttpHeaders();
        headers.add("svix-id", "");
        headers.add("svix-timestamp", "");
        headers.add("svix-signature", "");

        when(eventMapper.map(resendEvent))
            .thenReturn(statusUpdateEvent);

        mockMvc.perform(
            post("/webhooks/resend")
                .header("svix-id", "")
                .header("svix-timestamp", "")
                .header("svix-signature", "")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload)
        ).andExpect(status().isOk());

        InOrder inOrder = Mockito.inOrder(webhookExecutor, resendWebhookVerifier, updateMailDeliveryStatusUseCase);

        inOrder.verify(resendWebhookVerifier, times(1))
            .verify(payload, headers);
        inOrder.verify(webhookExecutor, times(1))
            .execute(any(Runnable.class));
        inOrder.verify(updateMailDeliveryStatusUseCase, times(1))
            .updateMailDeliveryStatus(statusUpdateEvent);
    }
}