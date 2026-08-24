package uz.ewallet.wallet.exception;

public class RecipientNotFoundException extends RuntimeException {
    public RecipientNotFoundException(String email) {
        super("Qabul qiluvchi topilmadi: " + email);
    }
}
