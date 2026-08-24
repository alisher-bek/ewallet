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
/*package uz.ewallet.notification.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.user-exchange}")
    private String userExchange;

    @Value("${app.rabbitmq.user-registered-routing-key}")
    private String routingKey;

    @Value("${app.rabbitmq.notification-queue}")
    private String queueName;

    @Bean
    public TopicExchange userExchange() {
        return ExchangeBuilder.topicExchange(userExchange).durable(true).build();
    }

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", userExchange + ".dlx")
                .build();
    }

    @Bean
    public Binding binding() {
        return BindingBuilder.bind(notificationQueue())
                .to(userExchange()).with(routingKey);
    }

    // DLQ
    @Bean
    public TopicExchange dlx() {
        return ExchangeBuilder.topicExchange(userExchange + ".dlx").durable(true).build();
    }

    @Bean
    public Queue notificationDlq() {
        return QueueBuilder.durable(queueName + ".dlq").build();
    }

    @Bean
    public Binding dlqBinding() {
        return BindingBuilder.bind(notificationDlq()).to(dlx()).with("#");
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper mapper) {
        return new Jackson2JsonMessageConverter(mapper);
    }
}*/
