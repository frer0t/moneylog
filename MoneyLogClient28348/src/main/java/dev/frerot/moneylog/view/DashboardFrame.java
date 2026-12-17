package dev.frerot.moneylog.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Point;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;

import com.formdev.flatlaf.FlatClientProperties;

import dev.frerot.moneylog.controller.DashboardController;
import dev.frerot.moneylog.controller.DashboardController.CategoryTotal;
import dev.frerot.moneylog.controller.DashboardController.DashboardData;
import dev.frerot.moneylog.controller.DashboardController.MonthTotal;
import dev.frerot.moneylog.dto.BudgetDto;
import dev.frerot.moneylog.enums.BudgetStatus;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.BoxedIcon;
import dev.frerot.moneylog.view.component.ColumnChart;
import dev.frerot.moneylog.view.component.AccentCard;
import dev.frerot.moneylog.view.component.CategoryIcons;
import dev.frerot.moneylog.view.component.MiniBlocks;
import dev.frerot.moneylog.view.component.RoundedPanel;
import dev.frerot.moneylog.view.component.ScrollablePanel;
import dev.frerot.moneylog.view.component.SplitBar;
import dev.frerot.moneylog.view.component.Ui;

public class DashboardFrame extends AppFrame {

    private static final String SUBTITLE = "Real-time insights into your money to help you decide better";
    private static final Color PILL_GRAY = new Color(0xF1F1F5);
    private static final Color DARK = new Color(0x1E1E2A);
    private static final Color DARK_ROW = new Color(0x2A2A38);
    private static final Color DARK_MUTED = new Color(0xA3A3B5);
    private static final Color WHITE_SOFT = new Color(255, 255, 255, 200);

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private final DashboardController controller = new DashboardController();
    private YearMonth selected = YearMonth.now();

    public DashboardFrame() {
        super(Page.DASHBOARD, greeting(), SUBTITLE);
        JButton month = new JButton(selected.format(MONTH), Ui.icon(RemixiconAL.CALENDAR_LINE, 16, Theme.TEXT));
        month.setHorizontalTextPosition(SwingConstants.RIGHT);
        month.setFont(Theme.font(Font.BOLD, 13f));
        month.putClientProperty(FlatClientProperties.STYLE, "arc:999; borderWidth:0; focusWidth:0;"
                + "innerFocusWidth:0; margin:9,16,9,16; background:#FFFFFF; hoverBackground:#F1F1F5");
        month.setIconTextGap(8);
        month.setToolTipText("Choose a month");
        month.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        month.addActionListener(e -> monthMenu(month).show(month, 0, month.getHeight() + 6));
        setHeaderAction(month);

        JLabel loading = Ui.muted("Loading your dashboard...");
        loading.setHorizontalAlignment(SwingConstants.CENTER);
        setContent(loading);
        load(loading);
    }

    private void load(Component source) {
        YearMonth month = selected;
        Async.run(source, () -> controller.load(month), this::render);
    }

    private JPopupMenu monthMenu(JButton button) {
        JPopupMenu menu = new JPopupMenu();
        YearMonth now = YearMonth.now();
        for (int i = 0; i < 12; i++) {
            YearMonth month = now.minusMonths(i);
            JMenuItem item = new JMenuItem(month.format(MONTH) + (i == 0 ? "  (this month)" : ""));
            item.setFont(Theme.font(month.equals(selected) ? Font.BOLD : Font.PLAIN, 13f));
            item.addActionListener(e -> {
                selected = month;
                button.setText(month.format(MONTH));
                load(button);
            });
            menu.add(item);
        }
        return menu;
    }

    private String period() {
        return selected.equals(YearMonth.now()) ? "this month" : "in " + selected.format(SHORT_MONTH);
    }

    private static String greeting() {
        String name = Session.displayName().trim();
        int space = name.indexOf(' ');
        return "Welcome back, " + (space > 0 ? name.substring(0, space) : name);
    }

    private void render(DashboardData data) {
        setTitles(greeting(), SUBTITLE);
        List<MonthTotal> months = data.months();
        MonthTotal previous = months.get(months.size() - 2);

        JPanel left = Ui.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.BOTH;
        c.gridy = 0;
        left.add(balanceCard(data), c);
        c.gridy = 1;
        c.weighty = 1;
        c.insets = new Insets(16, 0, 0, 0);
        left.add(chartCard(months), c);

        JPanel right = Ui.transparent(new GridBagLayout());
        GridBagConstraints r = new GridBagConstraints();
        r.fill = GridBagConstraints.BOTH;
        place(right, statCard("Income " + period(), RemixiconAL.ARROW_RIGHT_UP_LINE, data.monthIncome(),
                change(data.monthIncome(), previous.income(), true)), r, 0, 0, 1, 0.5, 0, 0, 0);
        place(right, statCard("Expenses " + period(), RemixiconAL.ARROW_LEFT_DOWN_LINE, data.monthExpenses(),
                change(data.monthExpenses(), previous.expenses(), false)), r, 1, 0, 1, 0.5, 0, 0, 16);
        place(right, savingsCard(data), r, 0, 1, 1, 0.5, 0, 16, 0);
        place(right, topSpendingCard(data.topExpenses()), r, 1, 1, 1, 0.5, 0, 16, 16);
        place(right, budgetsCard(data.budgets(), data.categoryIcons()), r, 0, 2, 2, 1, 1, 16, 0);

        ScrollablePanel body = new ScrollablePanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints b = new GridBagConstraints();
        b.fill = GridBagConstraints.BOTH;
        place(body, left, b, 0, 0, 1, 0.47, 1, 0, 0);
        place(body, right, b, 1, 0, 1, 0.53, 1, 0, 16);

        JScrollPane scroll = Ui.scroll(body);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        setContent(scroll);
        SwingUtilities.invokeLater(() -> scroll.getViewport().setViewPosition(new Point(0, 0)));
    }

    private static void place(JPanel panel, Component component, GridBagConstraints c, int x, int y, int width,
            double weightx, double weighty, int top, int left) {
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = width;
        c.weightx = weightx;
        c.weighty = weighty;
        c.insets = new Insets(top, left, 0, 0);
        panel.add(fixedWidth(component), c);
    }

    private static RoundedPanel card() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12), Theme.SURFACE, null, 20);
        card.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        return card;
    }

    private static JComponent cardTitle(Ikon icon, String title) {
        JPanel row = Ui.transparent(new BorderLayout(10, 0));
        row.add(new JLabel(new BoxedIcon(Ui.icon(icon, 16, Theme.TEXT), 34)), BorderLayout.WEST);
        row.add(Ui.label(title, Font.BOLD, 14f, Theme.TEXT), BorderLayout.CENTER);
        return row;
    }

    private JComponent balanceCard(DashboardData data) {
        RoundedPanel card = card();
        JPanel head = Ui.transparent(new BorderLayout());
        head.add(cardTitle(RemixiconMZ.WALLET_3_LINE, "Total balance"), BorderLayout.WEST);
        int count = data.accounts().size();
        head.add(centered(Ui.pill(count + (count == 1 ? " account" : " accounts"), Theme.TEXT, PILL_GRAY, RemixiconAL.BANK_LINE)),
                BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        BigDecimal net = data.monthIncome().subtract(data.monthExpenses());
        boolean up = net.signum() >= 0;
        JComponent pill = Ui.pill((up ? "+ " : "- ") + Formats.money(net.abs()) + " " + period(),
                up ? Theme.INCOME : Theme.DANGER, up ? Theme.INCOME_SOFT : Theme.DANGER_SOFT,
                up ? RemixiconAL.ARROW_RIGHT_UP_LINE : RemixiconAL.ARROW_RIGHT_DOWN_LINE);
        JPanel amount = Ui.column(10, Ui.label(Formats.money(data.totalBalance()), Font.BOLD, 34f, Theme.TEXT),
                Ui.flow(FlowLayout.LEFT, 0, pill));

        List<MonthTotal> recent = data.months().subList(data.months().size() - 6, data.months().size());
        double[] blocks = recent.stream().mapToDouble(m -> m.income().doubleValue()).toArray();
        JPanel middle = Ui.transparent(new BorderLayout());
        middle.add(amount, BorderLayout.WEST);
        JPanel blockHolder = Ui.transparent(new GridBagLayout());
        MiniBlocks mini = new MiniBlocks(blocks);
        mini.setToolTipText("Income over the last 6 months");
        blockHolder.add(mini);
        middle.add(blockHolder, BorderLayout.EAST);
        card.add(middle, BorderLayout.CENTER);

        JButton add = new JButton("New transaction", Ui.icon(RemixiconAL.ADD_CIRCLE_LINE, 17, Color.WHITE));
        add.setFont(Theme.font(Font.BOLD, 13f));
        add.putClientProperty(FlatClientProperties.STYLE, "arc:999; borderWidth:0; focusWidth:0; innerFocusWidth:0;"
                + "margin:11,16,11,16; background:#1E1E2A; foreground:#FFFFFF; hoverBackground:#2A2A38;"
                + "pressedBackground:#33334A");
        add.setIconTextGap(8);
        add.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        add.addActionListener(e -> go(Page.TRANSACTIONS));
        JButton account = pillButton("Add account", RemixiconAL.BANK_LINE);
        account.addActionListener(e -> go(Page.ACCOUNTS));
        JButton budget = pillButton("Set budget", RemixiconMZ.PIE_CHART_LINE);
        budget.addActionListener(e -> go(Page.BUDGETS));
        JPanel actions = new JPanel(new GridLayout(1, 3, 10, 0));
        actions.setOpaque(false);
        actions.add(add);
        actions.add(account);
        actions.add(budget);
        card.add(Ui.spaced(actions, 4), BorderLayout.SOUTH);
        return card;
    }

    private static JButton pillButton(String text, Ikon icon) {
        JButton button = new JButton(text, Ui.icon(icon, 16, Theme.TEXT));
        button.setIconTextGap(8);
        button.setFont(Theme.font(Font.BOLD, 13f));
        button.putClientProperty(FlatClientProperties.STYLE, "arc:999; borderWidth:0; focusWidth:0;"
                + "innerFocusWidth:0; margin:11,16,11,16; background:#F1F1F5; foreground:#1E1E2A;"
                + "hoverBackground:#E8E8EF; pressedBackground:#E0E0E9");
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private JComponent chartCard(List<MonthTotal> months) {
        RoundedPanel card = card();
        double[] values = months.stream().mapToDouble(m -> m.expenses().doubleValue()).toArray();
        BigDecimal total = months.stream().map(MonthTotal::expenses).reduce(BigDecimal.ZERO, BigDecimal::add);
        int highlight = 0;
        for (int i = 1; i < values.length; i++) {
            if (values[i] > values[highlight]) {
                highlight = i;
            }
        }
        BigDecimal average = total.divide(BigDecimal.valueOf(months.size()), 2, RoundingMode.HALF_UP);

        JPanel head = Ui.transparent(new BorderLayout());
        head.add(Ui.column(8, Ui.label("Spending overview", Font.BOLD, 14f, Theme.TEXT),
                inline(Ui.label(Formats.money(total), Font.BOLD, 24f, Theme.TEXT),
                        Ui.pill("Avg " + Formats.money(average) + " / month", Theme.TEXT, PILL_GRAY, RemixiconAL.BAR_CHART_2_LINE))),
                BorderLayout.WEST);
        head.add(north(Ui.pill("12 months to " + selected.format(SHORT_MONTH), Theme.TEXT, PILL_GRAY, RemixiconAL.CALENDAR_LINE)), BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        ColumnChart chart = new ColumnChart();
        chart.setData(months.stream().map(MonthTotal::label).toList(), values, highlight);
        chart.setPreferredSize(new Dimension(0, 230));
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private JComponent statCard(String title, Ikon icon, BigDecimal amount, JComponent footer) {
        RoundedPanel card = card();
        card.add(cardTitle(icon, title), BorderLayout.NORTH);
        card.add(Ui.label(Formats.money(amount), Font.BOLD, 22f, Theme.TEXT), BorderLayout.CENTER);
        card.add(Ui.flow(FlowLayout.LEFT, 0, footer), BorderLayout.SOUTH);
        return card;
    }

    private static JComponent change(BigDecimal current, BigDecimal previous, boolean higherIsGood) {
        if (previous.signum() == 0) {
            return Ui.pill(current.signum() == 0 ? "No activity yet" : "New this month", Theme.MUTED, PILL_GRAY);
        }
        BigDecimal percent = current.subtract(previous).multiply(BigDecimal.valueOf(100))
                .divide(previous, 1, RoundingMode.HALF_UP);
        boolean up = percent.signum() >= 0;
        boolean good = up == higherIsGood;
        String text = (up ? "+" : "") + percent.toPlainString() + "% vs last month";
        return Ui.pill(text, good ? Theme.INCOME : Theme.DANGER, good ? Theme.INCOME_SOFT : Theme.DANGER_SOFT,
                up ? RemixiconAL.ARROW_RIGHT_UP_LINE : RemixiconAL.ARROW_RIGHT_DOWN_LINE);
    }

    private JComponent savingsCard(DashboardData data) {
        RoundedPanel card = card();
        card.add(cardTitle(RemixiconMZ.SAFE_2_LINE, "Net savings"), BorderLayout.NORTH);
        BigDecimal income = data.monthIncome();
        BigDecimal expenses = data.monthExpenses();
        BigDecimal saved = income.subtract(expenses);

        JComponent rate;
        double spentShare;
        if (income.signum() == 0) {
            rate = Ui.pill("No income " + period(), Theme.MUTED, PILL_GRAY);
            spentShare = expenses.signum() > 0 ? 1 : 0;
        } else {
            double share = saved.doubleValue() / income.doubleValue();
            boolean good = share >= 0;
            rate = Ui.pill(Math.round(share * 100) + "% of income saved", good ? Theme.INCOME : Theme.DANGER,
                    good ? Theme.INCOME_SOFT : Theme.DANGER_SOFT, RemixiconMZ.SAFE_2_LINE);
            spentShare = Math.min(1, expenses.doubleValue() / income.doubleValue());
        }
        JLabel amount = Ui.label((saved.signum() < 0 ? "- " : "") + Formats.money(saved.abs()), Font.BOLD, 22f,
                saved.signum() < 0 ? Theme.DANGER : Theme.TEXT);
        card.add(Ui.column(8, amount, Ui.flow(FlowLayout.LEFT, 0, rate)), BorderLayout.CENTER);
        card.add(new SplitBar(List.of(
                new SplitBar.Segment("Expenses", spentShare, Theme.EXPENSE),
                new SplitBar.Segment("Savings", 1 - spentShare, Theme.INCOME))), BorderLayout.SOUTH);
        return card;
    }

    private JComponent topSpendingCard(List<CategoryTotal> top) {
        AccentCard card = new AccentCard(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        card.add(Ui.label("<html>Spending<br>report</html>", Font.BOLD, 16f, Color.WHITE), BorderLayout.NORTH);

        JPanel bottom = Ui.transparent(new BorderLayout(0, 10));
        JButton open = new JButton("Top categories " + period() + "  →");
        open.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_BORDERLESS);
        open.putClientProperty(FlatClientProperties.STYLE,
                "foreground:#FFFFFF; hoverBackground:null; pressedBackground:null; margin:0,0,0,0; focusWidth:0");
        open.setFont(Theme.font(Font.BOLD, 13f));
        open.setHorizontalAlignment(SwingConstants.LEFT);
        open.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        open.addActionListener(e -> go(Page.REPORTS));
        bottom.add(open, BorderLayout.NORTH);

        JPanel columns = new JPanel(new GridLayout(1, 3, 8, 0));
        columns.setOpaque(false);
        for (int i = 0; i < 3; i++) {
            CategoryTotal item = i < top.size() ? top.get(i) : null;
            JPanel column = Ui.column(3,
                    Ui.label(item == null ? "-" : item.name(), Font.PLAIN, 11.5f, WHITE_SOFT),
                    Ui.label(item == null ? "-" : Formats.compact(item.amount().doubleValue()), Font.BOLD, 15f,
                            Color.WHITE));
            column.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 2, 0, 0, new Color(255, 255, 255, 140)),
                    BorderFactory.createEmptyBorder(0, 8, 0, 0)));
            columns.add(fixedWidth(column));
        }
        bottom.add(columns, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private JComponent budgetsCard(List<BudgetDto> budgets, Map<Long, String> icons) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12), DARK, null, 20);
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        JPanel head = Ui.transparent(new BorderLayout());
        JPanel title = Ui.transparent(new BorderLayout(10, 0));
        RoundedPanel icon = new RoundedPanel(new GridBagLayout(), Color.WHITE, null, 12);
        icon.setPreferredSize(new Dimension(34, 34));
        icon.add(new JLabel(Ui.icon(RemixiconMZ.PIE_CHART_LINE, 16, DARK)));
        title.add(icon, BorderLayout.WEST);
        title.add(Ui.label("Budgets " + period() + "  ·  " + budgets.size(), Font.BOLD, 14f, Color.WHITE),
                BorderLayout.CENTER);
        head.add(title, BorderLayout.WEST);
        JButton add = new JButton("Add budget", Ui.icon(RemixiconAL.ADD_CIRCLE_FILL, 16, DARK));
        add.setIconTextGap(6);
        add.setFont(Theme.font(Font.BOLD, 12.5f));
        add.putClientProperty(FlatClientProperties.STYLE, "arc:999; borderWidth:0; focusWidth:0;"
                + "innerFocusWidth:0; margin:7,12,7,14; background:#FFFFFF; foreground:#1E1E2A;"
                + "hoverBackground:#EDEDF2");
        add.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        add.addActionListener(e -> go(Page.BUDGETS));
        head.add(centered(add), BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        JPanel list = Ui.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        if (budgets.isEmpty()) {
            JLabel empty = Ui.label("No budgets " + period() + " yet. Add one to keep your spending on track.",
                    Font.PLAIN, 13f, DARK_MUTED);
            empty.setHorizontalAlignment(SwingConstants.CENTER);
            empty.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 0));
            c.gridy = 0;
            list.add(empty, c);
        }
        for (int i = 0; i < budgets.size(); i++) {
            c.gridy = i;
            c.insets = new Insets(i == 0 ? 0 : 6, 0, 0, 0);
            list.add(budgetRow(budgets.get(i), icons), c);
        }
        c.gridy = Math.max(budgets.size(), 1);
        c.weighty = 1;
        list.add(Ui.transparent(new BorderLayout()), c);

        ScrollablePanel holder = new ScrollablePanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(list, BorderLayout.CENTER);
        holder.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setBackground(DARK);
        scroll.getVerticalScrollBar().setBackground(DARK);
        scroll.getVerticalScrollBar().setOpaque(false);
        scroll.getVerticalScrollBar().putClientProperty(FlatClientProperties.SCROLL_BAR_SHOW_BUTTONS, false);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().putClientProperty(FlatClientProperties.STYLE,
                "width:6; trackArc:999; thumbArc:999; track:#1E1E2A; thumb:#4A4A5E; hoverThumbColor:#5A5A70");
        scroll.setPreferredSize(new Dimension(1, 3 * 46));
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private static JComponent budgetRow(BudgetDto budget, Map<Long, String> icons) {
        Color color = budget.status() == BudgetStatus.exceeded ? Theme.DANGER
                : budget.status() == BudgetStatus.warning ? Theme.WARNING : new Color(0x4CC29F);
        int percent = budget.limitAmount().signum() == 0 ? 100
                : budget.spent().multiply(BigDecimal.valueOf(100))
                        .divide(budget.limitAmount(), 0, RoundingMode.HALF_UP).intValue();

        RoundedPanel row = new RoundedPanel(new GridBagLayout(), DARK_ROW, null, 14);
        row.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0;
        c.weightx = 0.34;
        JPanel name = Ui.transparent(new BorderLayout(8, 0));
        name.add(new JLabel(Ui.icon(CategoryIcons.of(icons.get(budget.categoryId())), 15, Color.WHITE)), BorderLayout.WEST);
        name.add(Ui.label(budget.categoryName(), Font.BOLD, 13f, Color.WHITE), BorderLayout.CENTER);
        row.add(fixedWidth(name), c);

        c.gridx = 1;
        c.weightx = 0;
        c.insets = new Insets(0, 8, 0, 10);
        JLabel pct = Ui.label(percent + "%", Font.BOLD, 12.5f, DARK_MUTED);
        pct.setPreferredSize(new Dimension(44, pct.getPreferredSize().height));
        pct.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(pct, c);

        c.gridx = 2;
        c.weightx = 0.3;
        c.insets = new Insets(0, 0, 0, 14);
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(Math.min(100, percent));
        bar.setForeground(color);
        bar.putClientProperty(FlatClientProperties.STYLE, "arc:999; background:#3A3A4C");
        bar.setPreferredSize(new Dimension(1, 8));
        row.add(bar, c);

        c.gridx = 3;
        c.weightx = 0.36;
        c.insets = new Insets(0, 0, 0, 0);
        JLabel money = Ui.label("<html><span style='color:#A3A3B5'>" + Formats.number(budget.spent())
                + " /</span> <b>" + Formats.money(budget.limitAmount()) + "</b></html>", Font.PLAIN, 12.5f,
                Color.WHITE);
        money.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(fixedWidth(money), c);
        return row;
    }

    private static JComponent fixedWidth(Component component) {
        JPanel holder = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(1, super.getPreferredSize().height);
            }
        };
        holder.setOpaque(false);
        holder.add(component);
        return holder;
    }

    private static JComponent centered(JComponent component) {
        JPanel holder = Ui.transparent(new GridBagLayout());
        holder.add(component);
        return holder;
    }

    private static JComponent inline(JComponent first, JComponent second) {
        JPanel row = Ui.transparent(new BorderLayout(10, 0));
        row.add(first, BorderLayout.WEST);
        row.add(centered(second), BorderLayout.CENTER);
        JPanel holder = Ui.transparent(new BorderLayout());
        holder.add(row, BorderLayout.WEST);
        return holder;
    }

    private static JComponent north(JComponent component) {
        JPanel holder = Ui.transparent(new BorderLayout());
        holder.add(component, BorderLayout.NORTH);
        return holder;
    }
}
