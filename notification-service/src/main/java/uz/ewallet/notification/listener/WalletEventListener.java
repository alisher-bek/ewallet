package uz.ewallet.notification.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import uz.ewallet.notification.dto.WalletTopupCompletedEvent;
import uz.ewallet.notification.dto.WalletTransferCompletedEvent;
import uz.ewallet.notification.service.NotificationService;

import java.io.IOException;

/**
 * wallet.* routing key'ga mos kelgan barcha eventlarni bitta navbatdan o'qiydi
 * (talab: "RabbitMQ'dan wallet.* eventlarni consume qiladi").
 *
 * Routing key orqali qaysi event turi kelganini aniqlaymiz, chunki bitta navbatga
 * ikkita xil shakldagi (topup / transfer) event tushadi.
 *
 * Xatolik holati: JSON parse bo'lmasa yoki noma'lum xatolik yuz bersa — xabar
 * requeue qilinmasdan (nack, requeue=false) rad etiladi, shu orqali navbat DLX
 * konfiguratsiyasi bo'yicha avtomatik DLQ'ga (notification.wallet-events.queue.dlq)
 * yo'naltiriladi va consumer o'lib qolmaydi.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WalletEventListener {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = "${app.rabbitmq.wallet-events-queue}")
    public void onWalletEvent(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();

        try {
            switch (routingKey) {
                case "wallet.topup.completed" -> {
                    WalletTopupCompletedEvent event =
                            objectMapper.readValue(message.getBody(), WalletTopupCompletedEvent.class);
                    notificationService.handleTopupCompleted(event);
                }
                case "wallet.transfer.completed" -> {
                    WalletTransferCompletedEvent event =
                            objectMapper.readValue(message.getBody(), WalletTransferCompletedEvent.class);
                    notificationService.handleTransferCompleted(event);
                }
                default -> log.warn("Noma'lum routing key, e'tiborga olinmadi: {}", routingKey);
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("Wallet eventini qayta ishlashda xatolik (buzuq xabar bo'lishi mumkin), DLQ'ga yuborilmoqda", ex);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
