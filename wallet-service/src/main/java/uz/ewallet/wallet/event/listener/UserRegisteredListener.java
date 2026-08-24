package uz.ewallet.wallet.event.listener;

import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import uz.ewallet.wallet.entity.Wallet;
import uz.ewallet.wallet.event.UserRegisteredEvent;
import uz.ewallet.wallet.repository.WalletRepository;

import java.io.IOException;

/**
 * user.registered eventini tinglab, foydalanuvchi uchun 0 balansli hamyon ochadi.
 *
 * Idempotentlik: at-least-once delivery bilan bir xil event ikki marta kelishi mumkin
 * (masalan consumer ack yubormasdan qulasa). existsByUserId tekshiruvi buni oldini oladi —
 * hamyon allaqachon bo'lsa, qayta yaratilmaydi.
 *
 * Xato holatlar: agar xabar parse bo'lmasa (buzuq JSON) — SimpleMessageListenerContainer
 * ManualAck bilan ishlagani uchun bu yerda try/catch orqali nack(requeue=false) qilinadi,
 * shu orqali consumer o'lib qolmaydi va xabar DLQ'ga (wallet.user-registered.queue.dlq) ketadi.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UserRegisteredListener {

    private final WalletRepository walletRepository;

    @RabbitListener(queues = "${app.rabbitmq.user-registered-queue}")
    @Transactional
    public void onUserRegistered(UserRegisteredEvent event, Message message, Channel channel) throws IOException {
        try {
            if (walletRepository.existsByUserId(event.userId())) {
                log.info("Wallet allaqachon mavjud, event e'tiborga olinmadi: userId={}", event.userId());
            } else {
                Wallet wallet = Wallet.builder()
                        .userId(event.userId())
                        .balance(0L)
                        .build();
                walletRepository.save(wallet);
                log.info("Yangi hamyon ochildi: userId={}", event.userId());
            }
            channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
        } catch (Exception ex) {
            log.error("user.registered eventini qayta ishlashda xatolik, DLQ'ga yuborilmoqda", ex);
            channel.basicNack(message.getMessageProperties().getDeliveryTag(), false, false);
        }
    }
}
