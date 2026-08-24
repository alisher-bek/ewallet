package uz.ewallet.notification.dto;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

public record WalletTransferCompletedEvent(
        UUID eventId,
        Long fromWalletId,
        Long fromUserId,
        Long toWalletId,
        Long toUserId,
        Long amount,
        Instant occurredAt
) implements Serializable {
}
