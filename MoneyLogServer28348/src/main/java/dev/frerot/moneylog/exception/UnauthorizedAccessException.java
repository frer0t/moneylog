package dev.frerot.moneylog.exception;

public class UnauthorizedAccessException extends MoneyLogException {

    private static final long serialVersionUID = 1L;

    public UnauthorizedAccessException(String message) {
        super(message);
    }
}
