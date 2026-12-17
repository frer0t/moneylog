package dev.frerot.moneylog.exception;

public class RecordNotFoundException extends MoneyLogException {

    private static final long serialVersionUID = 1L;

    public RecordNotFoundException(String message) {
        super(message);
    }
}
