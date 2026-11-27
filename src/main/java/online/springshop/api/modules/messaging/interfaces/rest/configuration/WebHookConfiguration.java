package online.springshop.api.modules.messaging.interfaces.rest.configuration;

import com.svix.Webhook;
import com.svix.exceptions.EmptyWebhookSecretException;
import online.springshop.api.configuration.AppProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration
public class WebHookConfiguration
{
    @Bean
    Webhook resendWebhookVerifier (
        AppProperties appProperties
    ) throws EmptyWebhookSecretException
    {
        return new Webhook(appProperties.RESEND().WEBHOOK_SECRET());
    }

    @Bean
    ExecutorService webhookExecutor ()
    {
        return new ThreadPoolExecutor(
            3,
            5,
            60,
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(100),
            new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }
}
