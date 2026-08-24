package uz.ewallet.auth.exception;

public class EmailAlreadyExistsException extends RuntimeException {
    public EmailAlreadyExistsException(String email) {
        super("Bu email allaqachon ro'yxatdan o'tgan: " + email);
    }
}
