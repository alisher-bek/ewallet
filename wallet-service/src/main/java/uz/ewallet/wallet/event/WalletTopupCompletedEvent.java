package uz.ewallet.wallet.event;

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

    public static WalletTopupCompletedEvent of(Long walletId, Long userId, Long amount, Long balanceAfter) {
        return new WalletTopupCompletedEvent(UUID.randomUUID(), walletId, userId, amount, balanceAfter, Instant.now());
    }
}
