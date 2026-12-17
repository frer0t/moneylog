package dev.frerot.moneylog.exception;

public class InsufficientBalanceException extends MoneyLogException {

    private static final long serialVersionUID = 1L;

    public InsufficientBalanceException(String message) {
        super(message);
    }
}
