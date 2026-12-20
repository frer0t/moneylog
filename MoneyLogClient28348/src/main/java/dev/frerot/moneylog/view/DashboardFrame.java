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
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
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
import dev.frerot.moneylog.controller.DashboardController.Overview;
import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.dto.BudgetDto;
import dev.frerot.moneylog.dto.TransactionDto;
import dev.frerot.moneylog.enums.AccountType;
import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.BoxedIcon;
import dev.frerot.moneylog.view.component.CategoryIcons;
import dev.frerot.moneylog.view.component.DotIcon;
import dev.frerot.moneylog.view.component.FillCard;
import dev.frerot.moneylog.view.component.GaugeChart;
import dev.frerot.moneylog.view.component.RoundedPanel;
import dev.frerot.moneylog.view.component.ScrollablePanel;
import dev.frerot.moneylog.view.component.SparkBars;
import dev.frerot.moneylog.view.component.StackedBars;
import dev.frerot.moneylog.view.component.Ui;

public class DashboardFrame extends AppFrame {

    private static final String SUBTITLE = "Real-time insights into your money to help you decide better";
    private static final Color PILL_GRAY = new Color(0xF1F1F5);
    private static final Color DARK = new Color(0x1E1E2A);
    private static final Color DARK_ROW = new Color(0x2E2E3E);
    private static final Color DARK_MUTED = new Color(0xA3A3B5);
    private static final Color SOFT_MUTED = new Color(0xB4B4C3);
    private static final Color[] PALETTE = { Theme.PRIMARY, new Color(0x6FC2AA), new Color(0xB5E0D3),
            new Color(0xDADBE3) };
    private static final Color[] EXTRA = { new Color(0x8DB7DA), new Color(0xF2C38B), new Color(0xC3A6E0) };
    private static final int GAP = 14;
    private static final int HISTORY_ROWS = 6;

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);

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

    @Override
    protected void dataChanged() {
        load(null);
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

        JPanel first = stack(new Component[] {
                statCard("Income", data.monthIncome(), change(data.monthIncome(), previous.income(), true)),
                statCard("Expenses", data.monthExpenses(), change(data.monthExpenses(), previous.expenses(), false)),
                topSpendingCard(data),
                quickActionsCard() }, new double[] { 0, 0, 1, 0 });

        JPanel pair = new JPanel(new GridLayout(1, 2, GAP, 0));
        pair.setOpaque(false);
        pair.add(budgetUsedCard(data.budgets()));
        pair.add(dailyCard(data));
        JPanel second = stack(new Component[] { balanceCard(data), pair, overviewCard(data.overview()) },
                new double[] { 0, 0, 1 });

        JPanel third = stack(new Component[] { historyCard(data.recent(), data.categoryIcons()),
                accountsCard(data.accounts()) }, new double[] { 1, 0 });

        ScrollablePanel body = new ScrollablePanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints b = new GridBagConstraints();
        b.fill = GridBagConstraints.BOTH;
        b.weighty = 1;
        b.gridy = 0;
        double[] widths = { 0.27, 0.40, 0.33 };
        JPanel[] columns = { first, second, third };
        for (int i = 0; i < columns.length; i++) {
            b.gridx = i;
            b.weightx = widths[i];
            b.insets = new Insets(0, i == 0 ? 0 : GAP, 0, 0);
            body.add(fixedWidth(columns[i]), b);
        }

        JScrollPane scroll = Ui.scroll(body);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        setContent(scroll);
        SwingUtilities.invokeLater(() -> scroll.getViewport().setViewPosition(new Point(0, 0)));
    }

    private static JPanel stack(Component[] items, double[] weights) {
        JPanel panel = Ui.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.BOTH;
        for (int i = 0; i < items.length; i++) {
            c.gridy = i;
            c.weighty = weights[i];
            c.insets = new Insets(i == 0 ? 0 : GAP, 0, 0, 0);
            panel.add(fixedWidth(items[i]), c);
        }
        return panel;
    }

    private static RoundedPanel card() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10), Theme.SURFACE, null, 22);
        card.setBorder(BorderFactory.createEmptyBorder(14, 18, 16, 18));
        return card;
    }

    private JComponent head(String title, Color color, JComponent right) {
        JPanel head = Ui.transparent(new BorderLayout(8, 0));
        head.add(Ui.label(title, Font.PLAIN, 15f, color), BorderLayout.WEST);
        if (right != null) {
            head.add(centered(right), BorderLayout.EAST);
        }
        return head;
    }

    private JButton arrow(Page target, String tip, Color background, Color hover, Color foreground) {
        return round(RemixiconAL.ARROW_RIGHT_UP_LINE, tip, background, hover, foreground, e -> go(target));
    }

    private static JButton round(Ikon icon, String tip, Color background, Color hover, Color foreground,
            ActionListener action) {
        JButton button = new JButton(Ui.icon(icon, 16, foreground));
        button.setToolTipText(tip);
        button.putClientProperty(FlatClientProperties.STYLE, "arc:999; borderWidth:0; focusWidth:0;"
                + "innerFocusWidth:0; margin:0,0,0,0; background:" + hex(background) + "; hoverBackground:"
                + hex(hover) + "; pressedBackground:" + hex(hover));
        button.setPreferredSize(new Dimension(32, 32));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(action);
        return button;
    }

    private static String hex(Color color) {
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }

    private static JLabel amount(BigDecimal value, float size, Color color, Color faint) {
        BigDecimal abs = value.abs();
        String number = Formats.number(abs);
        int dot = number.lastIndexOf('.');
        String sign = value.signum() < 0 ? "- " : "";
        JLabel label = Ui.label("<html><span style='color:" + hex(faint) + "; font-size:" + Math.round(size * 0.5f)
                + "pt'>" + Session.currency() + "</span> " + sign + number.substring(0, dot)
                + "<span style='color:" + hex(faint) + "'>" + number.substring(dot) + "</span></html>", Font.BOLD,
                size, color);
        return label;
    }

    private JComponent statCard(String title, BigDecimal value, JComponent badge) {
        RoundedPanel card = card();
        card.add(head(title, Theme.TEXT, badge), BorderLayout.NORTH);
        card.add(amount(value, 24f, Theme.TEXT, SOFT_MUTED), BorderLayout.CENTER);
        card.setToolTipText(title + " " + period());
        return card;
    }

    private static JComponent change(BigDecimal current, BigDecimal previous, boolean higherIsGood) {
        if (previous.signum() == 0) {
            return Ui.pill(current.signum() == 0 ? "No activity" : "New", Theme.MUTED, PILL_GRAY);
        }
        BigDecimal percent = current.subtract(previous).multiply(BigDecimal.valueOf(100))
                .divide(previous, 0, RoundingMode.HALF_UP);
        boolean up = percent.signum() >= 0;
        boolean good = up == higherIsGood;
        JComponent pill = Ui.pill(percent.abs().toPlainString() + "%", good ? Theme.INCOME : Theme.DANGER,
                good ? Theme.INCOME_SOFT : Theme.DANGER_SOFT,
                up ? RemixiconAL.ARROW_UP_S_FILL : RemixiconAL.ARROW_DOWN_S_FILL);
        pill.setToolTipText((up ? "Up " : "Down ") + percent.abs().toPlainString() + "% vs last month");
        return pill;
    }

    private JComponent topSpendingCard(DashboardData data) {
        RoundedPanel card = card();
        card.add(head("Top spending", Theme.TEXT,
                arrow(Page.TRANSACTIONS, "Open transactions", PILL_GRAY, new Color(0xE6E6EE), Theme.TEXT)),
                BorderLayout.NORTH);

        List<CategoryTotal> top = data.topExpenses();
        BigDecimal total = data.monthExpenses();
        BigDecimal listed = top.stream().map(CategoryTotal::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal other = total.subtract(listed);
        int count = top.size() + (other.signum() > 0 ? 1 : 0);
        double[] shares = new double[count];
        String[] names = new String[count];
        for (int i = 0; i < top.size(); i++) {
            shares[i] = top.get(i).amount().doubleValue();
            names[i] = top.get(i).name();
        }
        if (other.signum() > 0) {
            shares[count - 1] = other.doubleValue();
            names[count - 1] = DashboardController.OTHER;
        }
        Map<String, Color> known = seriesColors(data.overview().series());
        List<Color> free = new ArrayList<>(List.of(PALETTE[0], PALETTE[1], PALETTE[2], EXTRA[0], EXTRA[1],
                EXTRA[2]));
        free.removeAll(known.values());
        Color[] colors = new Color[count];
        for (int i = 0; i < count; i++) {
            Color color = known.get(names[i]);
            if (color == null) {
                color = free.isEmpty() ? PALETTE[3] : free.remove(0);
            }
            colors[i] = color;
        }
        card.add(new GaugeChart(shares, colors, Session.currency() + " " + Formats.compact(total.doubleValue()),
                "spent " + period()), BorderLayout.CENTER);

        JPanel legend = Ui.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        if (count == 0) {
            JLabel empty = Ui.label("No spending " + period() + " yet.", Font.PLAIN, 12f, Theme.MUTED);
            empty.setHorizontalAlignment(SwingConstants.CENTER);
            c.weightx = 1;
            legend.add(empty, c);
        }
        for (int i = 0; i < count; i++) {
            c.gridy = i;
            c.insets = new Insets(i == 0 ? 0 : 6, 0, 0, 0);
            c.gridx = 0;
            c.weightx = 0;
            legend.add(new JLabel(new DotIcon(colors[i], 8)), c);
            c.gridx = 1;
            c.weightx = 1;
            c.insets = new Insets(i == 0 ? 0 : 6, 8, 0, 8);
            legend.add(fixedWidth(Ui.label(names[i], Font.PLAIN, 12.5f, Theme.TEXT)), c);
            c.gridx = 2;
            c.weightx = 0;
            c.insets = new Insets(i == 0 ? 0 : 6, 0, 0, 0);
            long percent = Math.round(100 * shares[i] / total.doubleValue());
            legend.add(Ui.label(percent + "%", Font.BOLD, 12.5f, Theme.TEXT), c);
        }
        card.add(legend, BorderLayout.SOUTH);
        return card;
    }

    private JComponent quickActionsCard() {
        RoundedPanel card = card();
        card.add(head("Quick actions", Theme.TEXT, null), BorderLayout.NORTH);
        JPanel actions = new JPanel(new GridLayout(1, 3, 10, 0));
        actions.setOpaque(false);
        actions.add(tile("Transaction", RemixiconAL.ADD_LINE, Page.TRANSACTIONS, true));
        actions.add(tile("Account", RemixiconAL.BANK_LINE, Page.ACCOUNTS, false));
        actions.add(tile("Budget", RemixiconMZ.PIE_CHART_LINE, Page.BUDGETS, false));
        card.add(actions, BorderLayout.CENTER);
        return card;
    }

    private JButton tile(String text, Ikon icon, Page target, boolean primary) {
        JButton button = new JButton(text, Ui.icon(icon, 18, primary ? Color.WHITE : Theme.TEXT));
        button.setVerticalTextPosition(SwingConstants.BOTTOM);
        button.setHorizontalTextPosition(SwingConstants.CENTER);
        button.setIconTextGap(6);
        button.setFont(Theme.font(Font.BOLD, 11.5f));
        button.putClientProperty(FlatClientProperties.STYLE, "arc:16; borderWidth:0; focusWidth:0;"
                + "innerFocusWidth:0; margin:10,4,9,4;" + (primary
                        ? "background:#2E9178; foreground:#FFFFFF; hoverBackground:#237561; pressedBackground:#237561"
                        : "background:#F1F1F5; foreground:#1E1E2A; hoverBackground:#E6E6EE; pressedBackground:#E6E6EE"));
        button.setToolTipText(primary ? "New transaction" : "Open " + text.toLowerCase() + "s");
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> go(target));
        return button;
    }

    private JComponent balanceCard(DashboardData data) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14), Theme.PRIMARY_SOFT, null, 22);
        card.setBorder(BorderFactory.createEmptyBorder(14, 20, 16, 20));
        card.add(head("Total balance", Theme.PRIMARY_DARK,
                arrow(Page.ACCOUNTS, "Open accounts", Color.WHITE, new Color(0xF3FAF7), Theme.PRIMARY_DARK)),
                BorderLayout.NORTH);
        card.add(amount(data.totalBalance(), 36f, Theme.TEXT, new Color(0x8FC2B3)), BorderLayout.CENTER);

        BigDecimal net = data.monthIncome().subtract(data.monthExpenses());
        boolean up = net.signum() >= 0;
        JComponent flow = Ui.pill((up ? "+ " : "- ") + Formats.money(net.abs()), up ? Theme.INCOME : Theme.DANGER,
                Color.WHITE, up ? RemixiconAL.ARROW_UP_S_FILL : RemixiconAL.ARROW_DOWN_S_FILL);
        flow.setToolTipText("Net cash flow " + period());
        int count = data.accounts().size();
        JComponent accounts = Ui.pill(count + (count == 1 ? " account" : " accounts"), Theme.TEXT, Color.WHITE);

        JPanel bottom = Ui.transparent(new BorderLayout(10, 0));
        bottom.add(Ui.flow(FlowLayout.LEFT, 6, flow, accounts), BorderLayout.WEST);
        SparkBars spark = new SparkBars(data.dailySpending(), Theme.PRIMARY, new Color(0xC9E5DC), 38);
        spark.setToolTipText("Daily spending " + period());
        JPanel sparkHolder = Ui.transparent(new BorderLayout());
        sparkHolder.add(spark, BorderLayout.SOUTH);
        bottom.add(sparkHolder, BorderLayout.EAST);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private JComponent budgetUsedCard(List<BudgetDto> budgets) {
        BigDecimal limit = budgets.stream().map(BudgetDto::limitAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal spent = budgets.stream().map(BudgetDto::spent).reduce(BigDecimal.ZERO, BigDecimal::add);
        double share = limit.signum() == 0 ? 0 : spent.doubleValue() / limit.doubleValue();
        boolean over = share > 1;
        FillCard card = new FillCard(new BorderLayout(0, 10), Theme.SURFACE,
                over ? Theme.DANGER_SOFT : share >= 0.8 ? Theme.WARNING_SOFT : PILL_GRAY, share, 22);
        card.setBorder(BorderFactory.createEmptyBorder(14, 18, 16, 18));
        card.add(head("Budget used", Theme.TEXT,
                arrow(Page.BUDGETS, "Open budgets", Color.WHITE, PILL_GRAY, Theme.TEXT)), BorderLayout.NORTH);
        JComponent value;
        if (budgets.isEmpty()) {
            value = Ui.label("No budgets " + period(), Font.PLAIN, 13f, Theme.MUTED);
        } else {
            JLabel used = Ui.label(Formats.compact(spent.doubleValue()), Font.BOLD, 24f,
                    over ? Theme.DANGER : Theme.TEXT);
            JLabel of = Ui.label("/ " + Formats.compact(limit.doubleValue()), Font.PLAIN, 13f, Theme.MUTED);
            JPanel row = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 6, 0));
            row.add(used);
            row.add(of);
            value = row;
            card.setToolTipText(Math.round(share * 100) + "% of " + budgets.size() + " budgets used " + period());
        }
        JPanel holder = Ui.transparent(new BorderLayout());
        holder.add(value, BorderLayout.SOUTH);
        card.add(holder, BorderLayout.CENTER);
        return card;
    }

    private JComponent dailyCard(DashboardData data) {
        RoundedPanel card = card();
        boolean current = selected.equals(YearMonth.now());
        int length = selected.lengthOfMonth();
        int days = current ? LocalDate.now().getDayOfMonth() : length;
        BigDecimal average = data.monthExpenses().divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP);
        card.add(head("Daily average", Theme.TEXT,
                Ui.pill(current ? "Day " + days + " of " + length : length + " days", Theme.TEXT, PILL_GRAY)),
                BorderLayout.NORTH);

        JLabel note;
        if (current) {
            BigDecimal projected = average.multiply(BigDecimal.valueOf(length));
            BigDecimal limit = data.budgets().stream().map(BudgetDto::limitAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            boolean over = limit.signum() > 0 && projected.compareTo(limit) > 0;
            note = Ui.label("≈ " + Formats.compact(projected.doubleValue())
                    + (over ? ", over budget" : " by month end"), Font.PLAIN, 12f,
                    over ? Theme.DANGER : Theme.MUTED);
            card.setToolTipText("Spending so far divided by " + days + " days, projected to " + length + " days");
        } else {
            note = Ui.label("Spent per day " + period(), Font.PLAIN, 12f, Theme.MUTED);
        }
        JPanel holder = Ui.transparent(new BorderLayout());
        holder.add(Ui.column(4, amount(average, 22f, Theme.TEXT, SOFT_MUTED), note), BorderLayout.SOUTH);
        card.add(holder, BorderLayout.CENTER);
        return card;
    }

    private JComponent overviewCard(Overview overview) {
        RoundedPanel card = card();
        JPanel right = Ui.flow(FlowLayout.RIGHT, 8,
                Ui.pill("6 months", Theme.TEXT, PILL_GRAY, RemixiconAL.CALENDAR_LINE),
                arrow(Page.TRANSACTIONS, "Open transactions", PILL_GRAY, new Color(0xE6E6EE), Theme.TEXT));
        card.add(head("Spending overview", Theme.TEXT, right), BorderLayout.NORTH);

        Map<String, Color> known = seriesColors(overview.series());
        Color[] colors = overview.series().stream().map(known::get).toArray(Color[]::new);
        StackedBars chart = new StackedBars(overview.labels(), overview.values(), colors);
        chart.setPreferredSize(new Dimension(1, 150));
        card.add(chart, BorderLayout.CENTER);

        JPanel legend = Ui.transparent(new FlowLayout(FlowLayout.CENTER, 14, 0));
        for (int i = 0; i < colors.length; i++) {
            JLabel item = Ui.label(overview.series().get(i), Font.PLAIN, 11.5f, Theme.MUTED);
            item.setIcon(new DotIcon(colors[i], 8));
            item.setIconTextGap(6);
            legend.add(item);
        }
        if (colors.length == 0) {
            legend.add(Ui.label("No spending in the last 6 months", Font.PLAIN, 11.5f, Theme.MUTED));
        }
        card.add(legend, BorderLayout.SOUTH);
        return card;
    }

    private static Map<String, Color> seriesColors(List<String> series) {
        Map<String, Color> colors = new HashMap<>();
        for (int i = 0; i < series.size(); i++) {
            colors.put(series.get(i), DashboardController.OTHER.equals(series.get(i)) ? PALETTE[3] : PALETTE[i]);
        }
        return colors;
    }

    private JComponent historyCard(List<TransactionDto> recent, Map<Long, String> icons) {
        RoundedPanel card = card();
        card.add(head("Transaction history", Theme.TEXT,
                arrow(Page.TRANSACTIONS, "Open transactions", PILL_GRAY, new Color(0xE6E6EE), Theme.TEXT)),
                BorderLayout.NORTH);

        JPanel list = Ui.transparent(new GridBagLayout());
        RoundedPanel tabs = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 2, 0), PILL_GRAY, null, 999);
        tabs.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
        ButtonGroup group = new ButtonGroup();
        String[] names = { "All", "Income", "Spending" };
        List<Predicate<TransactionDto>> filters = List.of(t -> true, t -> t.type() == TransactionType.income,
                t -> t.type() == TransactionType.expense);
        for (int i = 0; i < names.length; i++) {
            Predicate<TransactionDto> filter = filters.get(i);
            JToggleButton tab = new JToggleButton(names[i]);
            tab.setFont(Theme.font(Font.BOLD, 12f));
            tab.putClientProperty(FlatClientProperties.STYLE, "arc:999; borderWidth:0; focusWidth:0;"
                    + "innerFocusWidth:0; margin:5,14,5,14; background:#F1F1F5; foreground:#8B8B9E;"
                    + "hoverBackground:#E8E8EF; selectedBackground:#FFFFFF; selectedForeground:#1E1E2A;"
                    + "pressedBackground:#FFFFFF");
            tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tab.addActionListener(e -> fillHistory(list, recent.stream().filter(filter).toList(), icons));
            group.add(tab);
            tabs.add(tab);
            if (i == 0) {
                tab.setSelected(true);
            }
        }
        fillHistory(list, recent, icons);

        JPanel center = Ui.transparent(new BorderLayout(0, 8));
        center.add(Ui.flow(FlowLayout.LEFT, 0, tabs), BorderLayout.NORTH);
        center.add(list, BorderLayout.CENTER);
        card.add(center, BorderLayout.CENTER);
        return card;
    }

    private void fillHistory(JPanel list, List<TransactionDto> items, Map<Long, String> icons) {
        list.removeAll();
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        int shown = Math.min(HISTORY_ROWS, items.size());
        if (shown == 0) {
            JLabel empty = Ui.label("No transactions yet.", Font.PLAIN, 12.5f, Theme.MUTED);
            empty.setHorizontalAlignment(SwingConstants.CENTER);
            empty.setBorder(BorderFactory.createEmptyBorder(24, 0, 24, 0));
            list.add(empty, c);
        }
        for (int i = 0; i < shown; i++) {
            c.gridy = i;
            list.add(historyRow(items.get(i), icons, i < shown - 1), c);
        }
        c.gridy = Math.max(shown, 1);
        c.weighty = 1;
        list.add(Ui.transparent(new BorderLayout()), c);
        list.revalidate();
        list.repaint();
    }

    private static JComponent historyRow(TransactionDto t, Map<Long, String> icons, boolean divider) {
        boolean income = t.type() == TransactionType.income;
        JPanel row = Ui.transparent(new BorderLayout(12, 0));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, divider ? 1 : 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(8, 0, 8, 0)));
        row.add(new JLabel(new BoxedIcon(Ui.icon(CategoryIcons.of(icons.get(t.categoryId())), 16, Theme.TEXT), 36, PILL_GRAY)),
                BorderLayout.WEST);
        String title = t.description() == null || t.description().isBlank() ? t.categoryName() : t.description();
        row.add(fixedWidth(Ui.column(2, Ui.label(title, Font.BOLD, 13f, Theme.TEXT),
                Ui.label(t.date().format(DAY) + "  ·  " + t.categoryName(), Font.PLAIN, 11.5f, Theme.MUTED))),
                BorderLayout.CENTER);
        row.add(centered(Ui.label((income ? "+" : "-") + Formats.number(t.amount()), Font.BOLD, 13f,
                income ? Theme.INCOME : Theme.TEXT)), BorderLayout.EAST);
        row.setToolTipText(t.accountName());
        return row;
    }

    private JComponent accountsCard(List<AccountDto> accounts) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12), DARK, null, 22);
        card.setBorder(BorderFactory.createEmptyBorder(14, 18, 16, 18));
        if (accounts.isEmpty()) {
            card.add(head("Accounts", Color.WHITE,
                    arrow(Page.ACCOUNTS, "Add an account", DARK_ROW, new Color(0x3A3A4C), Color.WHITE)),
                    BorderLayout.NORTH);
            card.add(Ui.label("Add your first account to start tracking.", Font.PLAIN, 13f, DARK_MUTED),
                    BorderLayout.CENTER);
            return card;
        }
        int[] index = { 0 };
        JLabel icon = new JLabel();
        JLabel name = Ui.label("", Font.BOLD, 14f, Color.WHITE);
        JLabel balance = new JLabel();
        JLabel type = Ui.label("", Font.BOLD, 11.5f, Color.WHITE);
        JLabel counter = Ui.label("", Font.BOLD, 11.5f, Color.WHITE);
        Runnable show = () -> {
            AccountDto account = accounts.get(index[0]);
            icon.setIcon(new BoxedIcon(Ui.icon(accountIcon(account.type()), 16, Color.WHITE), 34, DARK_ROW));
            name.setText(account.name());
            JLabel fresh = amount(account.balance(), 28f, Color.WHITE, DARK_MUTED);
            balance.setText(fresh.getText());
            balance.setFont(fresh.getFont());
            balance.setForeground(fresh.getForeground());
            type.setText(account.type() == AccountType.mobile_money ? "Mobile money" : Formats.label(account.type()));
            counter.setText((index[0] + 1) + " of " + accounts.size());
        };

        JPanel title = Ui.transparent(new BorderLayout(10, 0));
        title.add(icon, BorderLayout.WEST);
        title.add(fixedWidth(name), BorderLayout.CENTER);
        JButton previous = round(RemixiconAL.ARROW_LEFT_S_LINE, "Previous account", DARK_ROW, new Color(0x3A3A4C),
                Color.WHITE, e -> {
                    index[0] = (index[0] - 1 + accounts.size()) % accounts.size();
                    show.run();
                });
        JButton next = round(RemixiconAL.ARROW_RIGHT_S_LINE, "Next account", DARK_ROW, new Color(0x3A3A4C),
                Color.WHITE, e -> {
                    index[0] = (index[0] + 1) % accounts.size();
                    show.run();
                });
        previous.setEnabled(accounts.size() > 1);
        next.setEnabled(accounts.size() > 1);
        JPanel head = Ui.transparent(new BorderLayout(8, 0));
        head.add(title, BorderLayout.CENTER);
        head.add(centered(Ui.flow(FlowLayout.RIGHT, 6, previous, next)), BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);
        card.add(balance, BorderLayout.CENTER);
        card.add(Ui.flow(FlowLayout.LEFT, 6, darkPill(type), darkPill(counter)), BorderLayout.SOUTH);
        show.run();
        return card;
    }

    private static JComponent darkPill(JLabel label) {
        RoundedPanel pill = new RoundedPanel(new BorderLayout(), DARK_ROW, null, 999);
        pill.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        pill.add(label);
        return pill;
    }

    private static Ikon accountIcon(AccountType type) {
        return switch (type) {
            case bank -> RemixiconAL.BANK_LINE;
            case mobile_money -> RemixiconMZ.SMARTPHONE_LINE;
            case cash -> RemixiconAL.COINS_LINE;
        };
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
}
