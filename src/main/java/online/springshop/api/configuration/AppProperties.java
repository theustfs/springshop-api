package online.springshop.api.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app")
public record AppProperties (
    SECURITY SECURITY,
    RESEND RESEND,
    MAIL MAIL,
    RABBITMQ RABBITMQ,
    OUTBOX OUTBOX
)
{
    public record SECURITY (
        String tokenIssuer,
        Duration accessTokenDuration,
        String secretKey
    )
    {

    }

    public record RESEND (
        String API_KEY,
        String WEBHOOK_SECRET,
        String BASE_URL
    )
    {

    }

    public record MAIL (
        String FROM
    )
    {

    }

    public record RABBITMQ (
        QUEUES QUEUES
    )
    {
        public record QUEUES (
            QUEUE MESSAGING_ACCOUNT
        )
        {

        }

        public record QUEUE (
            Duration retryDelay,
            int retries
        )
        {

        }
    }

    public record OUTBOX (
        int pullingBatchSize
    )
    {

    }
}
