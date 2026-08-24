package uz.ewallet.auth.event;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import uz.ewallet.auth.config.RabbitMQConfig;

@Component
@RequiredArgsConstructor
public class UserRegisteredEventListener {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.user-events-exchange}")
    private String userEventsExchange;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(UserRegisteredEvent event) {

        rabbitTemplate.convertAndSend(
                userEventsExchange,
                RabbitMQConfig.ROUTING_KEY_USER_REGISTERED,
                event
        );
    }
}