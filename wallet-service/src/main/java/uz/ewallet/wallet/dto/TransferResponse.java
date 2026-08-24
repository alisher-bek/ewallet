package uz.ewallet.wallet.dto;

public record TransferResponse(
        Long fromWalletId,
        Long toWalletId,
        Long amount,
        Long fromBalanceAfter
) {
}
