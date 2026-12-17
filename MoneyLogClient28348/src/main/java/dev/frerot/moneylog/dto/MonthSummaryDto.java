package dev.frerot.moneylog.dto;

import java.io.Serializable;
import java.math.BigDecimal;

public record MonthSummaryDto(
        int year,
        int month,
        BigDecimal income,
        BigDecimal expenses,
        long transactions) implements Serializable {

    public BigDecimal net() {
        return income.subtract(expenses);
    }
}
