package dev.frerot.moneylog.view;

import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JTextField;

import org.kordamp.ikonli.remixicon.RemixiconAL;

import dev.frerot.moneylog.controller.BudgetController;
import dev.frerot.moneylog.controller.BudgetController.Data;
import dev.frerot.moneylog.dto.BudgetDto;
import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.enums.BudgetStatus;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.Option;
import dev.frerot.moneylog.view.component.Ui;

public class BudgetFrame extends CrudFrame<BudgetDto> {

    private final BudgetController controller = new BudgetController();
    private final JComboBox<Option<Long>> category = Ui.combo();
    private final JComboBox<Option<Integer>> month = Ui.combo();
    private final JComboBox<Integer> year = Ui.combo();
    private final JTextField limit = Ui.textField("0.00", RemixiconAL.COINS_LINE);

    private List<CategoryDto> categories = List.of();

    public BudgetFrame() {
        super(Page.BUDGETS, "Budgets", "Monthly spending limits per expense category", "budget");
        for (Month m : Month.values()) {
            month.addItem(new Option<>(m.getValue(), m.getDisplayName(TextStyle.FULL, Locale.ENGLISH)));
        }
        int now = YearMonth.now().getYear();
        for (int y = now - 1; y <= now + 1; y++) {
            year.addItem(y);
        }
        start();
    }

    @Override
    protected Column[] columns() {
        return new Column[] {
                new Column("Category", 150, Kind.TEXT),
                new Column("Month", 110, Kind.MONTH),
                new Column("Limit", 130, Kind.MONEY),
                new Column("Spent", 130, Kind.MONEY),
                new Column("Remaining", 130, Kind.MONEY),
                new Column("Status", 120, Kind.STATUS) };
    }

    @Override
    protected Object[] row(BudgetDto b) {
        return new Object[] { b.categoryName(), YearMonth.of(b.year(), b.month()), b.limitAmount(), b.spent(),
                b.remaining(), status(b.status()) };
    }

    private static Status status(BudgetStatus status) {
        return switch (status) {
            case ok -> new Status("On track", Theme.INCOME, Theme.INCOME_SOFT);
            case warning -> new Status("Near limit", Theme.WARNING, Theme.WARNING_SOFT);
            case exceeded -> new Status("Over budget", Theme.DANGER, Theme.DANGER_SOFT);
        };
    }

    @Override
    protected Async.Call<List<BudgetDto>> fetchCall() {
        return () -> {
            Data data = controller.load();
            categories = data.categories();
            return data.budgets();
        };
    }

    @Override
    protected void loaded() {
        Long keep = value(category);
        category.removeAllItems();
        for (CategoryDto c : categories) {
            category.addItem(new Option<>(c.id(), c.name()));
        }
        select(category, keep);
        long over = items().stream().filter(b -> b.status() == BudgetStatus.exceeded).count();
        setHeaderAction(over == 0
                ? Ui.pill("All budgets on track", Theme.INCOME, Theme.INCOME_SOFT, RemixiconAL.CHECKBOX_CIRCLE_LINE)
                : Ui.pill(over + (over == 1 ? " budget" : " budgets") + " over the limit", Theme.DANGER,
                        Theme.DANGER_SOFT, RemixiconAL.ERROR_WARNING_LINE));
    }

    @Override
    protected JComponent form() {
        return fields(
                Ui.field("Expense category", category),
                Ui.row(10, Ui.field("Month", month), Ui.field("Year", year)),
                Ui.field("Monthly limit", limit),
                Ui.hint("You get an email alert at 80% and when the limit is passed."));
    }

    @Override
    protected void fill(BudgetDto b) {
        select(category, b.categoryId());
        select(month, b.month());
        if (((DefaultComboBoxModel<Integer>) year.getModel()).getIndexOf(b.year()) < 0) {
            year.addItem(b.year());
        }
        year.setSelectedItem(b.year());
        limit.setText(b.limitAmount().toPlainString());
    }

    @Override
    protected void resetForm() {
        if (category.getItemCount() > 0) {
            category.setSelectedIndex(0);
        }
        select(month, YearMonth.now().getMonthValue());
        year.setSelectedItem(YearMonth.now().getYear());
        limit.setText("");
    }

    @Override
    protected Async.Call<?> saveCall(BudgetDto existing) throws ValidationException {
        BudgetDto budget = controller.build(existing == null ? null : existing.id(), value(category), value(month),
                (Integer) year.getSelectedItem(), limit.getText());
        return () -> controller.save(budget);
    }

    @Override
    protected Async.Call<?> deleteCall(BudgetDto b) {
        return () -> {
            controller.delete(b.id());
            return null;
        };
    }

    @Override
    protected String describe(BudgetDto b) {
        return "the " + b.categoryName() + " budget for " + Month.of(b.month()).getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " "
                + b.year();
    }
}
