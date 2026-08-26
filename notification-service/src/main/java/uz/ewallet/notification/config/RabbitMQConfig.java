package uz.ewallet.notification.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import uz.ewallet.notification.dto.WalletTopupCompletedEvent;
import uz.ewallet.notification.dto.WalletTransferCompletedEvent;

import java.util.Map;

@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.wallet-events-exchange}")
    private String walletEventsExchangeName;

    @Value("${app.rabbitmq.wallet-events-queue}")
    private String walletEventsQueueName;


    @Bean
    public TopicExchange walletEventsExchange() {
        return new TopicExchange(walletEventsExchangeName, true, false);
    }

    @Bean
    public Queue walletEventsQueue() {
        return QueueBuilder.durable(walletEventsQueueName)
                .withArgument("x-dead-letter-exchange", walletEventsQueueName + ".dlx")
                .withArgument("x-dead-letter-routing-key", walletEventsQueueName + ".dlq")
                .build();
    }

    @Bean
    public DirectExchange walletEventsDlx() {
        return new DirectExchange(walletEventsQueueName + ".dlx", true, false);
    }

    @Bean
    public Queue walletEventsDlq() {
        return QueueBuilder.durable(walletEventsQueueName + ".dlq").build();
    }

    @Bean
    public Binding walletEventsBinding() {
        return BindingBuilder.bind(walletEventsQueue())
                .to(walletEventsExchange())
                .with("wallet.#");
    }

    @Bean
    public Binding walletEventsDlqBinding() {
        return BindingBuilder.bind(walletEventsDlq())
                .to(walletEventsDlx())
                .with(walletEventsQueueName + ".dlq");
    }

    @Bean
    public Jackson2JsonMessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();

        typeMapper.setIdClassMapping(Map.of(
                "uz.ewallet.wallet.event.WalletTopupCompletedEvent", WalletTopupCompletedEvent.class,
                "uz.ewallet.wallet.event.WalletTransferCompletedEvent", WalletTransferCompletedEvent.class
        ));

        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}
