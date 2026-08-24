package uz.ewallet.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.ewallet.notification.dto.NotificationResponse;
import uz.ewallet.notification.dto.WalletTopupCompletedEvent;
import uz.ewallet.notification.dto.WalletTransferCompletedEvent;
import uz.ewallet.notification.entity.Notification;
import uz.ewallet.notification.entity.ProcessedEvent;
import uz.ewallet.notification.repository.NotificationRepository;
import uz.ewallet.notification.repository.ProcessedEventRepository;
import uz.ewallet.notification.util.MoneyFormatter;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ProcessedEventRepository processedEventRepository;

    /**
     * Deduplikatsiya: eventId oldin qayta ishlangan bo'lsa, hech narsa qilinmaydi.
     * ProcessedEvent yozuvi va Notification yozuvlari BITTA tranzaksiyada saqlanadi —
     * shu bilan "processed deb belgilandi, lekin bildirishnoma yaratilmadi" holati bo'lmaydi.
     */
    @Transactional
    public void handleTopupCompleted(WalletTopupCompletedEvent event) {
        if (processedEventRepository.existsByEventId(event.eventId())) {
            log.info("Event allaqachon qayta ishlangan (duplicate), e'tiborga olinmadi: eventId={}", event.eventId());
            return;
        }
        processedEventRepository.save(ProcessedEvent.builder()
                .eventId(event.eventId())
                .eventType("wallet.topup.completed")
                .build());

        notificationRepository.save(Notification.builder()
                .userId(event.userId())
                .title("Hamyon to'ldirildi")
                .message("Hamyoningiz " + MoneyFormatter.toSoumDisplay(event.amount()) + "ga to'ldirildi")
                .read(false)
                .build());
    }

    @Transactional
    public void handleTransferCompleted(WalletTransferCompletedEvent event) {
        if (processedEventRepository.existsByEventId(event.eventId())) {
            log.info("Event allaqachon qayta ishlangan (duplicate), e'tiborga olinmadi: eventId={}", event.eventId());
            return;
        }
        processedEventRepository.save(ProcessedEvent.builder()
                .eventId(event.eventId())
                .eventType("wallet.transfer.completed")
                .build());

        String amountDisplay = MoneyFormatter.toSoumDisplay(event.amount());

        notificationRepository.save(Notification.builder()
                .userId(event.fromUserId())
                .title("Transfer yuborildi")
                .message("Siz " + amountDisplay + " o'tkazdingiz")
                .read(false)
                .build());

        notificationRepository.save(Notification.builder()
                .userId(event.toUserId())
                .title("Transfer qabul qilindi")
                .message("Sizga " + amountDisplay + " o'tkazildi")
                .read(false)
                .build());
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> getMyNotifications(Long userId, Boolean read, Pageable pageable) {
        Page<Notification> page = (read == null)
                ? notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                : notificationRepository.findByUserIdAndReadOrderByCreatedAtDesc(userId, read, pageable);

        return page.map(n -> new NotificationResponse(n.getId(), n.getTitle(), n.getMessage(), n.isRead(), n.getCreatedAt()));
    }
}
