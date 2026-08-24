package uz.ewallet.wallet.exception;

public class SelfTransferException extends RuntimeException {
    public SelfTransferException() {
        super("O'zingizga transfer qila olmaysiz");
    }
}
