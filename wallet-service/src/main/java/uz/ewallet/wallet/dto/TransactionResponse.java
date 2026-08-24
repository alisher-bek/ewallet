package uz.ewallet.wallet.dto;

import uz.ewallet.wallet.entity.TransactionType;

import java.time.LocalDateTime;

public record TransactionResponse(
        Long id,
        TransactionType type,
        Long amount,
        Long balanceAfter,
        Long relatedWalletId,
        String description,
        LocalDateTime createdAt
) {
}
