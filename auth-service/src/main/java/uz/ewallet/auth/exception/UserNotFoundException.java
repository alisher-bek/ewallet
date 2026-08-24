package uz.ewallet.auth.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(Long id) {
        super("Foydalanuvchi topilmadi: id=" + id);
    }
}
