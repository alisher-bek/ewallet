package uz.ewallet.notification;

import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import uz.ewallet.notification.dto.WalletTopupCompletedEvent;
import uz.ewallet.notification.dto.WalletTransferCompletedEvent;
import uz.ewallet.notification.repository.NotificationRepository;
import uz.ewallet.notification.repository.ProcessedEventRepository;
import uz.ewallet.notification.service.NotificationService;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Talab: "notification-service: duplicate event testi" — at-least-once delivery
 * bilan bir xil event ikki marta kelsa, ikki marta bildirishnoma yaratilmasligi kerak.
 */
@Testcontainers
@SpringBootTest
class DuplicateEventTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("notification_db_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    NotificationService notificationService;

    @Autowired
    NotificationRepository notificationRepository;

    @Autowired
    ProcessedEventRepository processedEventRepository;

    @Test
    void duplicateTopupEvent_shouldCreateOnlyOneNotification() {
        UUID eventId = UUID.randomUUID();
        WalletTopupCompletedEvent event = new WalletTopupCompletedEvent(
                eventId, 1L, 7001L, 50_000L, 50_000L, Instant.now());

        notificationService.handleTopupCompleted(event);
        notificationService.handleTopupCompleted(event); // xuddi shu event ikkinchi marta keldi

        long notificationCount = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                        7001L, org.springframework.data.domain.PageRequest.of(0, 100))
                .getTotalElements();

        assertThat(notificationCount).isEqualTo(1);
        assertThat(processedEventRepository.existsByEventId(eventId)).isTrue();
    }

    @Test
    void duplicateTransferEvent_shouldCreateExactlyTwoNotificationsNotFour() {
        UUID eventId = UUID.randomUUID();
        WalletTransferCompletedEvent event = new WalletTransferCompletedEvent(
                eventId, 10L, 7002L, 11L, 7003L, 25_000L, Instant.now());

        notificationService.handleTransferCompleted(event);
        notificationService.handleTransferCompleted(event); // duplicate

        long senderNotifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                        7002L, org.springframework.data.domain.PageRequest.of(0, 100))
                .getTotalElements();
        long recipientNotifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                        7003L, org.springframework.data.domain.PageRequest.of(0, 100))
                .getTotalElements();

        assertThat(senderNotifications).isEqualTo(1);
        assertThat(recipientNotifications).isEqualTo(1);
    }

    @Test
    void differentEvents_shouldEachCreateNotification() {
        WalletTopupCompletedEvent first = new WalletTopupCompletedEvent(
                UUID.randomUUID(), 1L, 7004L, 10_000L, 10_000L, Instant.now());
        WalletTopupCompletedEvent second = new WalletTopupCompletedEvent(
                UUID.randomUUID(), 1L, 7004L, 20_000L, 30_000L, Instant.now());

        notificationService.handleTopupCompleted(first);
        notificationService.handleTopupCompleted(second);

        long notificationCount = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                        7004L, org.springframework.data.domain.PageRequest.of(0, 100))
                .getTotalElements();

        assertThat(notificationCount).isEqualTo(2);
    }
}
