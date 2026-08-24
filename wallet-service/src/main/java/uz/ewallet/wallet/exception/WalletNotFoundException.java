package uz.ewallet.wallet.exception;

public class WalletNotFoundException extends RuntimeException {
    public WalletNotFoundException(Long userId) {
        super("Hamyon topilmadi: userId=" + userId);
    }
}
