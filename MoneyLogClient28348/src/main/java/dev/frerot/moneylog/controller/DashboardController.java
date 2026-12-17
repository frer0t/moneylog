package dev.frerot.moneylog.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.dto.BudgetDto;
import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.dto.TransactionDto;
import dev.frerot.moneylog.dto.UserDto;
import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.util.ServerConnection;
import dev.frerot.moneylog.util.Session;

public class DashboardController {

    private static final int CHART_MONTHS = 12;

    public record MonthTotal(String label, BigDecimal income, BigDecimal expenses) {
    }

    public record CategoryTotal(String name, BigDecimal amount) {
    }

    public record DashboardData(
            UserDto user,
            List<AccountDto> accounts,
            BigDecimal totalBalance,
            BigDecimal monthIncome,
            BigDecimal monthExpenses,
            List<MonthTotal> months,
            List<BudgetDto> budgets,
            List<CategoryTotal> topExpenses,
            YearMonth month,
            Map<Long, String> categoryIcons) {
    }

    public DashboardData load(YearMonth selected) throws Exception {
        String token = Session.token();
        UserDto user = ServerConnection.auth().me(token);
        Session.setCurrency(user.currency());
        Session.setFullName(user.fullName());

        List<AccountDto> accounts = ServerConnection.accounts().list(token);
        BigDecimal total = accounts.stream().map(AccountDto::balance).reduce(BigDecimal.ZERO, BigDecimal::add);

        YearMonth current = selected;
        YearMonth first = current.minusMonths(CHART_MONTHS - 1L);
        LocalDate end = current.atEndOfMonth().isAfter(LocalDate.now()) ? LocalDate.now() : current.atEndOfMonth();
        List<TransactionDto> transactions = ServerConnection.transactions()
                .search(token, first.atDay(1), end, null, null, null);

        List<MonthTotal> months = new ArrayList<>();
        for (int i = 0; i < CHART_MONTHS; i++) {
            YearMonth month = first.plusMonths(i);
            BigDecimal income = sum(transactions, month, TransactionType.income);
            BigDecimal expenses = sum(transactions, month, TransactionType.expense);
            months.add(new MonthTotal(month.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH), income,
                    expenses));
        }
        MonthTotal now = months.get(months.size() - 1);

        List<BudgetDto> budgets = ServerConnection.budgets().list(token).stream()
                .filter(b -> b.month() == current.getMonthValue() && b.year() == current.getYear())
                .toList();

        Map<String, BigDecimal> byCategory = new LinkedHashMap<>();
        transactions.stream()
                .filter(t -> t.type() == TransactionType.expense && YearMonth.from(t.date()).equals(current))
                .forEach(t -> byCategory.merge(t.categoryName(), t.amount(), BigDecimal::add));
        List<CategoryTotal> top = byCategory.entrySet().stream()
                .map(e -> new CategoryTotal(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(CategoryTotal::amount).reversed())
                .limit(3)
                .toList();
        Map<Long, String> icons = new HashMap<>();
        for (CategoryDto category : ServerConnection.categories().list(token)) {
            if (category.icon() != null) {
                icons.put(category.id(), category.icon());
            }
        }
        return new DashboardData(user, accounts, total, now.income(), now.expenses(), months, budgets, top, current,
                icons);
    }

    private static BigDecimal sum(List<TransactionDto> transactions, YearMonth month, TransactionType type) {
        return transactions.stream()
                .filter(t -> t.type() == type && YearMonth.from(t.date()).equals(month))
                .map(TransactionDto::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
