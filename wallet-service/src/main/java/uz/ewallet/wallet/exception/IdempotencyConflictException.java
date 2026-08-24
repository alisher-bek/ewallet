package uz.ewallet.wallet.exception;

/** Bir xil Idempotency-Key, lekin boshqa so'rov tanasi bilan qayta yuborilganda — HTTP 409. */
public class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException(String message) {
        super(message);
    }
}
