package dev.frerot.moneylog.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;

import com.formdev.flatlaf.FlatClientProperties;

import dev.frerot.moneylog.controller.DashboardController;
import dev.frerot.moneylog.controller.DashboardController.DashboardData;
import dev.frerot.moneylog.controller.DashboardController.MonthTotal;
import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.dto.BudgetDto;
import dev.frerot.moneylog.dto.TransactionDto;
import dev.frerot.moneylog.enums.AccountType;
import dev.frerot.moneylog.enums.BudgetStatus;
import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.Badge;
import dev.frerot.moneylog.view.component.BarChart;
import dev.frerot.moneylog.view.component.RoundedPanel;
import dev.frerot.moneylog.view.component.ScrollablePanel;
import dev.frerot.moneylog.view.component.Ui;

public class DashboardFrame extends AppFrame {

    private final DashboardController controller = new DashboardController();

    public DashboardFrame() {
        super(Page.DASHBOARD, greeting(), "Here's your money at a glance");
        JLabel loading = Ui.muted("Loading your dashboard...");
        loading.setHorizontalAlignment(SwingConstants.CENTER);
        setContent(loading);
        Async.run(loading, controller::load, this::render);
    }

    private static String greeting() {
        String name = Session.displayName().trim();
        int space = name.indexOf(' ');
        return "Welcome back, " + (space > 0 ? name.substring(0, space) : name);
    }

    private void render(DashboardData data) {
        setTitles(greeting(), "Here's your money at a glance - "
                + LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)));

        ScrollablePanel body = new ScrollablePanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;

        List<MonthTotal> months = data.months();
        MonthTotal previous = months.get(months.size() - 2);

        place(body, Ui.row(16,
                statCard("Total balance", RemixiconMZ.WALLET_3_LINE, Theme.PRIMARY, Theme.PRIMARY_SOFT, data.totalBalance(),
                        Ui.pill(data.accounts().size() + (data.accounts().size() == 1 ? " account" : " accounts"),
                                Theme.PRIMARY, Theme.PRIMARY_SOFT)),
                statCard("Income this month", RemixiconAL.ARROW_RIGHT_UP_LINE, Theme.INCOME, Theme.INCOME_SOFT, data.monthIncome(),
                        change(data.monthIncome(), previous.income(), true)),
                statCard("Expenses this month", RemixiconAL.ARROW_LEFT_DOWN_LINE, Theme.EXPENSE, Theme.EXPENSE_SOFT, data.monthExpenses(),
                        change(data.monthExpenses(), previous.expenses(), false))),
                c, 0, 0, 2, 1, 0, 0);

        c.weighty = 0;
        place(body, chartCard(months), c, 0, 1, 1, 0.63, 16, 0);
        place(body, budgetsCard(data.budgets()), c, 1, 1, 1, 0.37, 16, 16);
        c.weighty = 1;
        place(body, recentCard(data.recent()), c, 0, 2, 1, 0.63, 16, 0);
        place(body, accountsCard(data.accounts()), c, 1, 2, 1, 0.37, 16, 16);

        JScrollPane scroll = Ui.scroll(body);
        setContent(scroll);
        SwingUtilities.invokeLater(() -> scroll.getViewport().setViewPosition(new Point(0, 0)));
    }

    private static void place(JPanel panel, Component component, GridBagConstraints c, int x, int y, int width,
            double weightx, int top, int left) {
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = width;
        c.weightx = weightx;
        c.insets = new Insets(top, left, 0, 0);
        if (width == 1) {
            JPanel fixed = new JPanel(new BorderLayout()) {
                @Override
                public Dimension getPreferredSize() {
                    return new Dimension(1, super.getPreferredSize().height);
                }
            };
            fixed.setOpaque(false);
            fixed.add(component);
            component = fixed;
        }
        panel.add(component, c);
    }

    private static JComponent statCard(String title, Ikon icon, Color color, Color soft, BigDecimal amount,
            JComponent footer) {
        RoundedPanel card = Ui.card();
        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        top.add(Badge.icon(icon, color, soft, 36), BorderLayout.WEST);
        top.add(Ui.label(title, Font.BOLD, 13.5f, Theme.TEXT), BorderLayout.CENTER);
        card.add(top, BorderLayout.NORTH);
        card.add(Ui.label(Formats.money(amount), Font.BOLD, 24f, Theme.TEXT), BorderLayout.CENTER);
        card.add(Ui.flow(FlowLayout.LEFT, 0, footer), BorderLayout.SOUTH);
        return card;
    }

    private static JComponent change(BigDecimal current, BigDecimal previous, boolean higherIsGood) {
        if (previous.signum() == 0) {
            return Ui.pill(current.signum() == 0 ? "No activity yet" : "New this month", Theme.MUTED,
                    Theme.BACKGROUND);
        }
        BigDecimal percent = current.subtract(previous).multiply(BigDecimal.valueOf(100))
                .divide(previous, 1, RoundingMode.HALF_UP);
        boolean up = percent.signum() >= 0;
        boolean good = up == higherIsGood;
        String text = (up ? "+" : "") + percent.toPlainString() + "% vs last month";
        return Ui.pill(text, good ? Theme.INCOME : Theme.DANGER, good ? Theme.INCOME_SOFT : Theme.DANGER_SOFT);
    }

    private static JComponent cardHeader(String title, String subtitle, JComponent right) {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Ui.column(2, Ui.heading(title), Ui.muted(subtitle)), BorderLayout.WEST);
        if (right != null) {
            JPanel holder = Ui.transparent(new GridBagLayout());
            holder.add(right);
            header.add(holder, BorderLayout.EAST);
        }
        return header;
    }

    private static JComponent chartCard(List<MonthTotal> months) {
        RoundedPanel card = Ui.card();
        card.add(cardHeader("Income vs expenses", "Last 6 months",
                Ui.flow(FlowLayout.RIGHT, 14, legend("Income", Theme.INCOME), legend("Expenses", Theme.EXPENSE))),
                BorderLayout.NORTH);
        BarChart chart = new BarChart();
        double[] income = new double[months.size()];
        double[] expenses = new double[months.size()];
        for (int i = 0; i < months.size(); i++) {
            income[i] = months.get(i).income().doubleValue();
            expenses[i] = months.get(i).expenses().doubleValue();
        }
        chart.setData(months.stream().map(MonthTotal::label).toList(), income, expenses);
        chart.setPreferredSize(new Dimension(0, 220));
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private static JComponent legend(String text, Color color) {
        JPanel item = new JPanel(new BorderLayout(6, 0));
        item.setOpaque(false);
        RoundedPanel dot = new RoundedPanel(null, color, null, 4);
        dot.setPreferredSize(new Dimension(10, 10));
        JPanel dotHolder = Ui.transparent(new GridBagLayout());
        dotHolder.add(dot);
        item.add(dotHolder, BorderLayout.WEST);
        item.add(Ui.label(text, Font.PLAIN, 12f, Theme.MUTED), BorderLayout.CENTER);
        return item;
    }

    private JComponent budgetsCard(List<BudgetDto> budgets) {
        RoundedPanel card = Ui.card();
        JButton manage = Ui.linkButton("Manage");
        manage.addActionListener(e -> Navigator.go(this, Page.BUDGETS));
        card.add(cardHeader("Budgets", "This month", manage), BorderLayout.NORTH);
        if (budgets.isEmpty()) {
            card.add(empty("No budgets for this month yet."), BorderLayout.CENTER);
            return card;
        }
        JPanel list = Ui.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTH;
        int shown = Math.min(budgets.size(), 4);
        for (int i = 0; i < shown; i++) {
            c.gridy = i;
            c.insets = new Insets(i == 0 ? 4 : 16, 0, 0, 0);
            list.add(budgetRow(budgets.get(i)), c);
        }
        c.gridy = shown;
        c.weighty = 1;
        list.add(Ui.transparent(new BorderLayout()), c);
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private static JComponent budgetRow(BudgetDto budget) {
        Color color = statusColor(budget.status());
        Color soft = budget.status() == BudgetStatus.exceeded ? Theme.DANGER_SOFT
                : budget.status() == BudgetStatus.warning ? Theme.WARNING_SOFT : Theme.INCOME_SOFT;
        String status = budget.status() == BudgetStatus.exceeded ? "Over budget"
                : budget.status() == BudgetStatus.warning ? "Near limit" : "On track";

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Ui.label(budget.categoryName(), Font.BOLD, 13f, Theme.TEXT), BorderLayout.WEST);
        top.add(Ui.pill(status, color, soft), BorderLayout.EAST);

        int percent = budget.limitAmount().signum() == 0 ? 100
                : budget.spent().multiply(BigDecimal.valueOf(100))
                        .divide(budget.limitAmount(), 0, RoundingMode.HALF_UP).intValue();
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(Math.min(100, percent));
        bar.setForeground(color);
        bar.putClientProperty(FlatClientProperties.STYLE, "arc:999; background:#F0F0F5");
        bar.setPreferredSize(new Dimension(0, 8));

        JLabel detail = Ui.label(Formats.money(budget.spent()) + " of " + Formats.money(budget.limitAmount())
                + "  (" + percent + "%)", Font.PLAIN, 12f, Theme.MUTED);
        return Ui.column(7, top, bar, detail);
    }

    private static Color statusColor(BudgetStatus status) {
        return status == BudgetStatus.exceeded ? Theme.DANGER
                : status == BudgetStatus.warning ? Theme.WARNING : Theme.INCOME;
    }

    private JComponent recentCard(List<TransactionDto> recent) {
        RoundedPanel card = Ui.card();
        JButton viewAll = Ui.linkButton("View all");
        viewAll.addActionListener(e -> Navigator.go(this, Page.TRANSACTIONS));
        card.add(cardHeader("Recent transactions", "Your latest activity", viewAll), BorderLayout.NORTH);
        if (recent.isEmpty()) {
            card.add(empty("No transactions yet."), BorderLayout.CENTER);
            return card;
        }
        DefaultTableModel model = new DefaultTableModel(
                new Object[] { "Date", "Description", "Category", "Amount" }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (TransactionDto t : recent) {
            boolean income = t.type() == TransactionType.income;
            model.addRow(new Object[] { Formats.date(t.date()),
                    t.description() == null || t.description().isBlank() ? "-" : t.description(),
                    t.categoryName(), Formats.signedMoney(t.amount(), income) });
        }
        JTable table = Ui.table(model);
        table.setAutoCreateRowSorter(false);
        table.setRowSelectionAllowed(false);
        table.setFocusable(false);
        DefaultTableCellRenderer amount = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused,
                    int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(t, value, false, false, row, column);
                label.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                label.setFont(Theme.font(Font.BOLD, 13f));
                label.setForeground(String.valueOf(value).startsWith("+") ? Theme.INCOME : Theme.TEXT);
                return label;
            }
        };
        amount.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(3).setCellRenderer(amount);
        int[] widths = { 120, 220, 120, 170 };
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        JPanel holder = Ui.transparent(new BorderLayout());
        holder.add(table.getTableHeader(), BorderLayout.NORTH);
        holder.add(table, BorderLayout.CENTER);
        card.add(holder, BorderLayout.CENTER);
        return card;
    }

    private JComponent accountsCard(List<AccountDto> accounts) {
        RoundedPanel card = Ui.card();
        JButton manage = Ui.linkButton("Manage");
        manage.addActionListener(e -> Navigator.go(this, Page.ACCOUNTS));
        card.add(cardHeader("Accounts", "Balances right now", manage), BorderLayout.NORTH);
        if (accounts.isEmpty()) {
            card.add(empty("No accounts yet."), BorderLayout.CENTER);
            return card;
        }
        JPanel list = Ui.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < accounts.size(); i++) {
            c.gridy = i;
            c.insets = new Insets(i == 0 ? 4 : 14, 0, 0, 0);
            list.add(accountRow(accounts.get(i)), c);
        }
        c.gridy = accounts.size();
        c.weighty = 1;
        list.add(Ui.transparent(new BorderLayout()), c);
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private static JComponent accountRow(AccountDto account) {
        Color color = account.type() == AccountType.bank ? Theme.PRIMARY
                : account.type() == AccountType.cash ? Theme.INCOME : Theme.WARNING;
        Color soft = account.type() == AccountType.bank ? Theme.PRIMARY_SOFT
                : account.type() == AccountType.cash ? Theme.INCOME_SOFT : Theme.WARNING_SOFT;
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        Ikon icon = account.type() == AccountType.bank ? RemixiconAL.BANK_LINE
                : account.type() == AccountType.cash ? RemixiconAL.COINS_LINE : RemixiconMZ.SMARTPHONE_LINE;
        row.add(Badge.icon(icon, color, soft, 36), BorderLayout.WEST);
        row.add(Ui.column(2, Ui.label(account.name(), Font.BOLD, 13f, Theme.TEXT),
                Ui.label(Formats.label(account.type()), Font.PLAIN, 12f, Theme.MUTED)), BorderLayout.CENTER);
        JPanel amount = Ui.transparent(new GridBagLayout());
        amount.add(Ui.label(Formats.money(account.balance()), Font.BOLD, 13.5f, Theme.TEXT));
        row.add(amount, BorderLayout.EAST);
        return row;
    }

    private static JComponent empty(String text) {
        JLabel label = Ui.muted(text);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setBorder(BorderFactory.createEmptyBorder(24, 0, 24, 0));
        return label;
    }
}
