package uz.ewallet.notification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * At-least-once delivery bilan kelgan RabbitMQ eventlarini deduplikatsiya qilish uchun.
 * eventId ustidagi UNIQUE constraint bir xil eventni ikkinchi marta qayta ishlashning
 * (va shu bilan ikkinchi bildirishnoma yaratilishining) oldini oladi.
 */
@Entity
@Table(name = "processed_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProcessedEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "processed_at", nullable = false, updatable = false)
    private LocalDateTime processedAt;

    @PrePersist
    void onCreate() {
        this.processedAt = LocalDateTime.now();
    }
}
