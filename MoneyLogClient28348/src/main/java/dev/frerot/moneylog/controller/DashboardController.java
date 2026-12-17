package dev.frerot.moneylog.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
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
    private static final int OVERVIEW_MONTHS = 6;
    private static final int OVERVIEW_SERIES = 3;
    private static final int RECENT = 20;
    public static final String OTHER = "Other";

    public record MonthTotal(String label, BigDecimal income, BigDecimal expenses) {
    }

    public record CategoryTotal(String name, BigDecimal amount) {
    }

    public record Overview(List<String> labels, List<String> series, double[][] values) {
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
            Map<Long, String> categoryIcons,
            List<TransactionDto> recent,
            double[] dailySpending,
            Overview overview) {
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
        List<TransactionDto> recent = transactions.stream()
                .sorted(Comparator.comparing(TransactionDto::date).thenComparing(TransactionDto::id).reversed())
                .limit(RECENT)
                .toList();
        double[] daily = new double[current.lengthOfMonth()];
        transactions.stream()
                .filter(t -> t.type() == TransactionType.expense && YearMonth.from(t.date()).equals(current))
                .forEach(t -> daily[t.date().getDayOfMonth() - 1] += t.amount().doubleValue());
        return new DashboardData(user, accounts, total, now.income(), now.expenses(), months, budgets, top, current,
                icons, recent, daily, overview(transactions, current));
    }

    private static Overview overview(List<TransactionDto> transactions, YearMonth current) {
        YearMonth first = current.minusMonths(OVERVIEW_MONTHS - 1L);
        List<TransactionDto> expenses = transactions.stream()
                .filter(t -> t.type() == TransactionType.expense && !YearMonth.from(t.date()).isBefore(first))
                .toList();
        Map<String, BigDecimal> totals = new HashMap<>();
        expenses.forEach(t -> totals.merge(t.categoryName(), t.amount(), BigDecimal::add));
        List<String> series = new ArrayList<>(totals.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(OVERVIEW_SERIES)
                .map(Map.Entry::getKey)
                .toList());
        boolean other = totals.size() > series.size();
        if (other) {
            series.add(OTHER);
        }
        List<String> labels = new ArrayList<>();
        double[][] values = new double[OVERVIEW_MONTHS][series.size()];
        for (int i = 0; i < OVERVIEW_MONTHS; i++) {
            labels.add(first.plusMonths(i).getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
        }
        for (TransactionDto t : expenses) {
            int month = (int) first.until(YearMonth.from(t.date()), ChronoUnit.MONTHS);
            int index = series.indexOf(t.categoryName());
            if (index < 0) {
                index = series.size() - 1;
            }
            values[month][index] += t.amount().doubleValue();
        }
        return new Overview(labels, series, values);
    }

    private static BigDecimal sum(List<TransactionDto> transactions, YearMonth month, TransactionType type) {
        return transactions.stream()
                .filter(t -> t.type() == type && YearMonth.from(t.date()).equals(month))
                .map(TransactionDto::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
