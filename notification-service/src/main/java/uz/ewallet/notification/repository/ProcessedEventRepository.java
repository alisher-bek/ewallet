package uz.ewallet.notification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.ewallet.notification.entity.ProcessedEvent;

import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, Long> {
    boolean existsByEventId(UUID eventId);
}
