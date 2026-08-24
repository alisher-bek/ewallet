package uz.ewallet.wallet.dto;

public record WalletResponse(
        Long walletId,
        Long userId,
        Long balance
) {
}
