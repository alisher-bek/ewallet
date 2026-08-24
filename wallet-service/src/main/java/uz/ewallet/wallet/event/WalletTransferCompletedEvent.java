package uz.ewallet.wallet.event;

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

    public static WalletTransferCompletedEvent of(Long fromWalletId, Long fromUserId,
                                                    Long toWalletId, Long toUserId, Long amount) {
        return new WalletTransferCompletedEvent(UUID.randomUUID(), fromWalletId, fromUserId,
                toWalletId, toUserId, amount, Instant.now());
    }
}
