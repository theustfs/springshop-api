package online.springshop.api.modules.messaging.interfaces.rest;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.svix.Webhook;
import com.svix.exceptions.WebhookVerificationException;
import lombok.RequiredArgsConstructor;
import online.springshop.api.modules.messaging.application.model.MailDeliveryStatusUpdateEvent;
import online.springshop.api.modules.messaging.application.usecase.UpdateMailDeliveryStatusUseCase;
import online.springshop.api.modules.messaging.interfaces.rest.mapper.ResendEventMapper;
import online.springshop.api.modules.messaging.interfaces.rest.request.ResendEvent;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.ExecutorService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/webhooks/resend")
public class ResendWebHook
{
    private final ObjectMapper objectMapper;
    private final ResendEventMapper eventMapper;
    private final Webhook resendWebhookVerifier;
    private final ExecutorService webhookExecutor;
    private final UpdateMailDeliveryStatusUseCase updateMailDeliveryStatusUseCase;

    @PostMapping
    public ResponseEntity<Object> receiveEvent (
        @RequestHeader("svix-id") String svixId,
        @RequestHeader("svix-timestamp") String svixTimestamp,
        @RequestHeader("svix-signature") String svixSignature,
        @RequestBody String payload
    ) throws JsonProcessingException
    {
        HttpHeaders headers = new HttpHeaders();
        headers.add("svix-id", svixId);
        headers.add("svix-timestamp", svixTimestamp);
        headers.add("svix-signature", svixSignature);

        try
        {
            resendWebhookVerifier.verify(payload, headers);
        }
        catch (WebhookVerificationException ex)
        {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        ResendEvent resendEvent = objectMapper.readValue(payload, ResendEvent.class);
        MailDeliveryStatusUpdateEvent statusUpdateEvent = eventMapper.map(resendEvent);

        webhookExecutor.execute(() -> updateMailDeliveryStatusUseCase.updateMailDeliveryStatus(statusUpdateEvent));

        return ResponseEntity.ok().build();
    }
}
