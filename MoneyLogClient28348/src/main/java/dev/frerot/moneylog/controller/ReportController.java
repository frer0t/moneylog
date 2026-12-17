package dev.frerot.moneylog.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;

import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.dto.BudgetDto;
import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.dto.CategoryTotalDto;
import dev.frerot.moneylog.dto.MonthSummaryDto;
import dev.frerot.moneylog.dto.TransactionDto;
import dev.frerot.moneylog.dto.UserActivityDto;
import dev.frerot.moneylog.enums.BudgetStatus;
import dev.frerot.moneylog.enums.Role;
import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.report.CsvExporter;
import dev.frerot.moneylog.report.ExcelExporter;
import dev.frerot.moneylog.report.PdfExporter;
import dev.frerot.moneylog.report.Report;
import dev.frerot.moneylog.report.Report.Column;
import dev.frerot.moneylog.report.Report.Highlight;
import dev.frerot.moneylog.report.Report.Kind;
import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.ServerConnection;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.UiValidator;

public class ReportController {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    public enum ReportType {
        STATEMENT("Transaction statement", "Every transaction in a date range", RemixiconAL.FILE_LIST_3_LINE, false),
        MONTHLY("Monthly summary", "Income, expenses and savings per month", RemixiconAL.BAR_CHART_2_LINE, false),
        CATEGORY("Spending by category", "Total and share for each category", RemixiconMZ.PIE_CHART_LINE, false),
        BUDGET("Budget vs actual", "Limits, spending and status per budget", RemixiconAL.FLAG_LINE, false),
        USERS("Users activity", "All users with their accounts and activity", RemixiconMZ.TEAM_LINE, true);

        private final String label;
        private final String description;
        private final Ikon icon;
        private final boolean adminOnly;

        ReportType(String label, String description, Ikon icon, boolean adminOnly) {
            this.label = label;
            this.description = description;
            this.icon = icon;
            this.adminOnly = adminOnly;
        }

        public String label() {
            return label;
        }

        public String description() {
            return description;
        }

        public Ikon icon() {
            return icon;
        }

        public boolean adminOnly() {
            return adminOnly;
        }
    }

    public enum Format {
        PDF("pdf"), EXCEL("xlsx"), CSV("csv");

        private final String extension;

        Format(String extension) {
            this.extension = extension;
        }

        public String extension() {
            return extension;
        }
    }

    public record Params(ReportType type, LocalDate from, LocalDate to, Long accountId, Long categoryId, int year,
            YearMonth month, TransactionType kind) {
    }

    public record Options(List<AccountDto> accounts, List<CategoryDto> categories) {
    }

    public Options options() throws Exception {
        String token = Session.token();
        return new Options(ServerConnection.accounts().list(token), ServerConnection.categories().list(token));
    }

    public void validate(Params params) throws ValidationException {
        UiValidator.dateRange(params.from(), params.to());
        if (params.type() == ReportType.USERS && !Session.isAdmin()) {
            throw new ValidationException("Only administrators can see the users report");
        }
    }

    public Report build(Params params) throws Exception {
        return switch (params.type()) {
            case STATEMENT -> statement(params);
            case MONTHLY -> monthly(params.year());
            case CATEGORY -> category(params);
            case BUDGET -> budget(params.month());
            case USERS -> users();
        };
    }

    public void export(Report report, Format format, Path file) throws IOException {
        switch (format) {
            case PDF -> PdfExporter.export(report, file);
            case EXCEL -> ExcelExporter.export(report, file);
            case CSV -> CsvExporter.export(report, file);
        }
    }

    public String fileName(Report report, Format format) {
        String slug = report.title().toLowerCase(Locale.ENGLISH).replaceAll("[^a-z0-9]+", "-");
        return "money-log-" + slug + "-" + LocalDate.now() + "." + format.extension();
    }

    private Report statement(Params params) throws Exception {
        List<TransactionDto> transactions = ServerConnection.transactions().search(Session.token(), params.from(),
                params.to(), params.accountId(), params.categoryId(), null);
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expenses = BigDecimal.ZERO;
        List<Object[]> rows = new ArrayList<>();
        for (TransactionDto t : transactions) {
            boolean in = t.type() == TransactionType.income;
            if (in) {
                income = income.add(t.amount());
            } else {
                expenses = expenses.add(t.amount());
            }
            rows.add(new Object[] { t.date(), t.description() == null ? "" : t.description(), t.categoryName(),
                    t.accountName(), Formats.label(t.type()), in ? t.amount() : t.amount().negate() });
        }
        BigDecimal net = income.subtract(expenses);
        return new Report("Transaction statement", range(params.from(), params.to()),
                List.of(new Column("Date", Kind.DATE, 1.1f), new Column("Description", Kind.TEXT, 2.2f),
                        new Column("Category", Kind.TEXT, 1.3f), new Column("Account", Kind.TEXT, 1.4f),
                        new Column("Type", Kind.TEXT, 0.9f), new Column("Amount", Kind.SIGNED_MONEY, 1.5f)),
                rows, new Object[] { null, "Net for " + rows.size() + " transactions", null, null, null, net },
                List.of(new Highlight("Income", Formats.money(income)),
                        new Highlight("Expenses", Formats.money(expenses)),
                        new Highlight("Net", (net.signum() < 0 ? "- " : "") + Formats.money(net.abs())),
                        new Highlight("Transactions", String.valueOf(rows.size()))));
    }

    private Report monthly(int year) throws Exception {
        List<MonthSummaryDto> months = ServerConnection.reports().monthlySummary(Session.token(), year);
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expenses = BigDecimal.ZERO;
        long count = 0;
        List<Object[]> rows = new ArrayList<>();
        for (MonthSummaryDto m : months) {
            if (YearMonth.of(m.year(), m.month()).isAfter(YearMonth.now())) {
                continue;
            }
            income = income.add(m.income());
            expenses = expenses.add(m.expenses());
            count += m.transactions();
            rows.add(new Object[] { YearMonth.of(m.year(), m.month()), m.income(), m.expenses(), m.net(),
                    rate(m.net(), m.income()), m.transactions() });
        }
        BigDecimal net = income.subtract(expenses);
        return new Report("Monthly summary", "January to December " + year,
                List.of(new Column("Month", Kind.TEXT, 1.4f), new Column("Income", Kind.MONEY, 1.5f),
                        new Column("Expenses", Kind.MONEY, 1.5f), new Column("Net savings", Kind.SIGNED_MONEY, 1.5f),
                        new Column("Savings rate", Kind.PERCENT, 1f), new Column("Transactions", Kind.NUMBER, 1.3f)),
                rows, new Object[] { "Total " + year, income, expenses, net, rate(net, income), count },
                List.of(new Highlight("Total income", Formats.money(income)),
                        new Highlight("Total expenses", Formats.money(expenses)),
                        new Highlight("Net savings", (net.signum() < 0 ? "- " : "") + Formats.money(net.abs())),
                        new Highlight("Savings rate", String.format(Locale.ENGLISH, "%.1f%%", rate(net, income)))));
    }

    private Report category(Params params) throws Exception {
        TransactionType kind = params.kind() == null ? TransactionType.expense : params.kind();
        List<CategoryTotalDto> totals = ServerConnection.reports().categoryTotals(Session.token(), params.from(),
                params.to(), kind);
        BigDecimal sum = totals.stream().map(CategoryTotalDto::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        long count = totals.stream().mapToLong(CategoryTotalDto::transactions).sum();
        List<Object[]> rows = new ArrayList<>();
        for (CategoryTotalDto c : totals) {
            rows.add(new Object[] { c.category(), c.transactions(), c.total(), rate(c.total(), sum) });
        }
        String noun = kind == TransactionType.income ? "Income" : "Spending";
        return new Report(noun + " by category", range(params.from(), params.to()),
                List.of(new Column("Category", Kind.TEXT, 2f), new Column("Transactions", Kind.NUMBER, 1.3f),
                        new Column("Total", Kind.MONEY, 1.5f), new Column("Share", Kind.PERCENT, 1f)),
                rows, new Object[] { "Total", count, sum, sum.signum() == 0 ? 0d : 100d },
                List.of(new Highlight("Total " + noun.toLowerCase(), Formats.money(sum)),
                        new Highlight("Categories", String.valueOf(totals.size())),
                        new Highlight("Top category", totals.isEmpty() ? "-" : totals.get(0).category())));
    }

    private Report budget(YearMonth month) throws Exception {
        List<BudgetDto> budgets = ServerConnection.budgets().list(Session.token()).stream()
                .filter(b -> b.month() == month.getMonthValue() && b.year() == month.getYear())
                .toList();
        BigDecimal limit = BigDecimal.ZERO;
        BigDecimal spent = BigDecimal.ZERO;
        int over = 0;
        List<Object[]> rows = new ArrayList<>();
        for (BudgetDto b : budgets) {
            limit = limit.add(b.limitAmount());
            spent = spent.add(b.spent());
            over += b.status() == BudgetStatus.exceeded ? 1 : 0;
            rows.add(new Object[] { b.categoryName(), b.limitAmount(), b.spent(), b.remaining(),
                    rate(b.spent(), b.limitAmount()), status(b.status()) });
        }
        BigDecimal remaining = limit.subtract(spent);
        return new Report("Budget vs actual", month.format(MONTH),
                List.of(new Column("Category", Kind.TEXT, 1.8f), new Column("Limit", Kind.MONEY, 1.4f),
                        new Column("Spent", Kind.MONEY, 1.4f), new Column("Remaining", Kind.SIGNED_MONEY, 1.4f),
                        new Column("Used", Kind.PERCENT, 0.9f), new Column("Status", Kind.TEXT, 1.1f)),
                rows, new Object[] { "Total", limit, spent, remaining, rate(spent, limit), null },
                List.of(new Highlight("Total limit", Formats.money(limit)),
                        new Highlight("Total spent", Formats.money(spent)),
                        new Highlight("Budgets", String.valueOf(budgets.size())),
                        new Highlight("Over budget", String.valueOf(over))));
    }

    private Report users() throws Exception {
        List<UserActivityDto> users = ServerConnection.reports().userActivity(Session.token());
        long active = users.stream().filter(UserActivityDto::active).count();
        long admins = users.stream().filter(u -> u.role() == Role.admin).count();
        long transactions = users.stream().mapToLong(UserActivityDto::transactions).sum();
        List<Object[]> rows = new ArrayList<>();
        for (UserActivityDto u : users) {
            rows.add(new Object[] { u.username(), u.fullName() == null ? "" : u.fullName(), u.email(),
                    u.role() == Role.admin ? "Administrator" : "Member", u.active() ? "Active" : "Deactivated",
                    u.accounts(), u.transactions(), u.joined() });
        }
        return new Report("Users activity", "All users as of " + LocalDate.now().format(DAY),
                List.of(new Column("Username", Kind.TEXT, 1.2f), new Column("Full name", Kind.TEXT, 1.6f),
                        new Column("Email", Kind.TEXT, 2.2f), new Column("Role", Kind.TEXT, 1.2f),
                        new Column("Status", Kind.TEXT, 1.1f), new Column("Accounts", Kind.NUMBER, 0.9f),
                        new Column("Transactions", Kind.NUMBER, 1.1f), new Column("Joined", Kind.DATE, 1.2f)),
                rows, null,
                List.of(new Highlight("Users", String.valueOf(users.size())),
                        new Highlight("Active", String.valueOf(active)),
                        new Highlight("Administrators", String.valueOf(admins)),
                        new Highlight("Transactions", String.format(Locale.ENGLISH, "%,d", transactions))));
    }

    private static double rate(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.signum() == 0) {
            return 0;
        }
        return part.multiply(BigDecimal.valueOf(100)).divide(whole, 1, RoundingMode.HALF_UP).doubleValue();
    }

    private static String status(BudgetStatus status) {
        return switch (status) {
            case ok -> "On track";
            case warning -> "Near limit";
            case exceeded -> "Over budget";
        };
    }

    private static String range(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return "All time";
        }
        if (from == null) {
            return "Up to " + to.format(DAY);
        }
        if (to == null) {
            return "From " + from.format(DAY);
        }
        return from.format(DAY) + " to " + to.format(DAY);
    }
}
