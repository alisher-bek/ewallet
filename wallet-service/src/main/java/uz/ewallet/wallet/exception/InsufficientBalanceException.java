package uz.ewallet.wallet.exception;

/** Balans yetarli emas — spesifikatsiya bo'yicha HTTP 422 qaytarilishi kerak. */
public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException() {
        super("Mablag' yetarli emas");
    }
}
