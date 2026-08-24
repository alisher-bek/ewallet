package uz.ewallet.auth.exception;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Email yoki parol noto'g'ri");
    }
}
