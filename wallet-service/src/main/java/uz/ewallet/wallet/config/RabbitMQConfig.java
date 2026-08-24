package uz.ewallet.wallet.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String ROUTING_KEY_USER_REGISTERED = "user.registered";
    public static final String ROUTING_KEY_TOPUP_COMPLETED = "wallet.topup.completed";
    public static final String ROUTING_KEY_TRANSFER_COMPLETED = "wallet.transfer.completed";

    @Value("${app.rabbitmq.user-events-exchange}")
    private String userEventsExchangeName;

    @Value("${app.rabbitmq.wallet-events-exchange}")
    private String walletEventsExchangeName;

    @Value("${app.rabbitmq.user-registered-queue}")
    private String userRegisteredQueueName;

    // ---- Exchange'lar ----

    /** auth-service tomonidan e'lon qilingan exchange — wallet-service uni ham (idempotent) e'lon qiladi,
     *  chunki servislar qaysi tartibda ishga tushishi noma'lum. */
    @Bean
    public TopicExchange userEventsExchange() {
        return new TopicExchange(userEventsExchangeName, true, false);
    }

    /** wallet-service o'zi egasi bo'lgan exchange — topup/transfer eventlari shu yerga chiqadi. */
    @Bean
    public TopicExchange walletEventsExchange() {
        return new TopicExchange(walletEventsExchangeName, true, false);
    }

    // ---- user.registered consumer queue + DLQ ----

    @Bean
    public Queue userRegisteredQueue() {
        return QueueBuilder.durable(userRegisteredQueueName)
                .withArgument("x-dead-letter-exchange", userRegisteredQueueName + ".dlx")
                .withArgument("x-dead-letter-routing-key", userRegisteredQueueName + ".dlq")
                .build();
    }

    @Bean
    public DirectExchange userRegisteredDlx() {
        return new DirectExchange(userRegisteredQueueName + ".dlx", true, false);
    }

    @Bean
    public Queue userRegisteredDlq() {
        return QueueBuilder.durable(userRegisteredQueueName + ".dlq").build();
    }

    @Bean
    public Binding userRegisteredBinding() {
        return BindingBuilder.bind(userRegisteredQueue())
                .to(userEventsExchange())
                .with(ROUTING_KEY_USER_REGISTERED);
    }

    @Bean
    public Binding userRegisteredDlqBinding() {
        return BindingBuilder.bind(userRegisteredDlq())
                .to(userRegisteredDlx())
                .with(userRegisteredQueueName + ".dlq");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
