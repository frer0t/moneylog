package dev.frerot.moneylog.exception;

public class InvalidCredentialsException extends MoneyLogException {

    private static final long serialVersionUID = 1L;

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
