package dev.frerot.moneylog.exception;

public class InvalidOtpException extends MoneyLogException {

    private static final long serialVersionUID = 1L;

    public InvalidOtpException(String message) {
        super(message);
    }
}
