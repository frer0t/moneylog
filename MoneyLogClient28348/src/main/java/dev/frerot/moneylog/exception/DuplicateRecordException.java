package dev.frerot.moneylog.exception;

public class DuplicateRecordException extends MoneyLogException {

    private static final long serialVersionUID = 1L;

    public DuplicateRecordException(String message) {
        super(message);
    }
}
