package uz.ewallet.wallet.event.publisher;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import uz.ewallet.wallet.config.RabbitMQConfig;
import uz.ewallet.wallet.event.WalletTopupCompletedEvent;
import uz.ewallet.wallet.event.WalletTransferCompletedEvent;

@Component
@RequiredArgsConstructor
public class WalletEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.wallet-events-exchange}")
    private String walletEventsExchange;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishTopupCompleted(WalletTopupCompletedEvent event) {
        rabbitTemplate.convertAndSend(walletEventsExchange, RabbitMQConfig.ROUTING_KEY_TOPUP_COMPLETED, event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishTransferCompleted(WalletTransferCompletedEvent event) {
        rabbitTemplate.convertAndSend(walletEventsExchange, RabbitMQConfig.ROUTING_KEY_TRANSFER_COMPLETED, event);
    }
}
