package dev.frerot.moneylog.exception;

public class BudgetExceededException extends MoneyLogException {

    private static final long serialVersionUID = 1L;

    public BudgetExceededException(String message) {
        super(message);
    }
}
