package dev.frerot.moneylog.exception;

public class ValidationException extends MoneyLogException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
