package uz.ewallet.notification.dto;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

public record WalletTopupCompletedEvent(
        UUID eventId,
        Long walletId,
        Long userId,
        Long amount,
        Long balanceAfter,
        Instant occurredAt
) implements Serializable {
}
