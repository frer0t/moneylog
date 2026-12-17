package dev.frerot.moneylog.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.kordamp.ikonli.remixicon.RemixiconAL;

import dev.frerot.moneylog.controller.TransactionController;
import dev.frerot.moneylog.controller.TransactionController.Data;
import dev.frerot.moneylog.controller.TransactionController.Filter;
import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.dto.TransactionDto;
import dev.frerot.moneylog.enums.CategoryType;
import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.exception.BudgetExceededException;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Dialogs;
import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.Option;
import dev.frerot.moneylog.view.component.Ui;

public class TransactionFrame extends CrudFrame<TransactionDto> {

    private final TransactionController controller = new TransactionController();

    private final JTextField from = onShell(Ui.textField("From  YYYY-MM-DD"));
    private final JTextField to = onShell(Ui.textField("To  YYYY-MM-DD"));
    private final JComboBox<Option<Long>> accountFilter = onShell(Ui.combo());
    private final JComboBox<Option<Long>> categoryFilter = onShell(Ui.combo());

    private final JComboBox<Option<TransactionType>> type = Ui.combo();
    private final JTextField amount = Ui.textField("0.00", RemixiconAL.COINS_LINE);
    private final JTextField date = Ui.textField("YYYY-MM-DD", RemixiconAL.CALENDAR_LINE);
    private final JComboBox<Option<Long>> account = Ui.combo();
    private final JComboBox<Option<Long>> category = Ui.combo();
    private final JTextField description = Ui.textField("e.g. Groceries at Simba", RemixiconAL.FILE_TEXT_LINE);
    private final JTextField tags = Ui.textField("e.g. family, weekend", RemixiconAL.HASHTAG);

    private List<AccountDto> accounts = List.of();
    private List<CategoryDto> categories = List.of();
    private TransactionDto pending;

    public TransactionFrame() {
        super(Page.TRANSACTIONS, "Transactions", "Every income and expense, with filters", "transaction");
        type.addItem(new Option<>(TransactionType.expense, "Expense"));
        type.addItem(new Option<>(TransactionType.income, "Income"));
        type.addActionListener(e -> fillCategories(category, value(type), value(category)));
        accountFilter.addItem(new Option<>(null, "All accounts"));
        categoryFilter.addItem(new Option<>(null, "All categories"));
        start();
    }

    @Override
    protected JComponent filters() {
        from.setPreferredSize(new Dimension(170, 46));
        to.setPreferredSize(new Dimension(170, 46));
        accountFilter.setPreferredSize(new Dimension(170, 46));
        categoryFilter.setPreferredSize(new Dimension(170, 46));
        JButton apply = Ui.primaryButton("Filter");
        apply.setIcon(Ui.icon(RemixiconAL.FILTER_3_LINE, 16, Color.WHITE));
        apply.addActionListener(e -> refresh());
        JButton reset = Ui.linkButton("Reset");
        reset.addActionListener(e -> {
            from.setText("");
            to.setText("");
            accountFilter.setSelectedIndex(0);
            categoryFilter.setSelectedIndex(0);
            refresh();
        });
        JPanel row = Ui.flow(FlowLayout.LEFT, 0);
        JComponent[] items = { from, to, accountFilter, categoryFilter, apply, reset };
        for (int i = 0; i < items.length; i++) {
            if (i > 0) {
                row.add(Box.createHorizontalStrut(8));
            }
            row.add(items[i]);
        }
        return row;
    }

    @Override
    protected Column[] columns() {
        return new Column[] {
                new Column("Date", 110, Kind.DATE),
                new Column("Description", 210, Kind.TEXT),
                new Column("Category", 120, Kind.TEXT),
                new Column("Account", 130, Kind.TEXT),
                new Column("Tags", 120, Kind.TEXT),
                new Column("Amount", 160, Kind.SIGNED_MONEY) };
    }

    @Override
    protected Object[] row(TransactionDto t) {
        boolean income = t.type() == TransactionType.income;
        return new Object[] { t.date(),
                t.description() == null ? "-" : t.description(),
                t.categoryName(), t.accountName(),
                t.tags() == null || t.tags().isEmpty() ? "" : String.join(", ", t.tags()),
                income ? t.amount() : t.amount().negate() };
    }

    @Override
    protected Async.Call<List<TransactionDto>> fetchCall() throws ValidationException {
        Filter filter = controller.filter(from.getText(), to.getText(), value(accountFilter), value(categoryFilter));
        return () -> {
            Data data = controller.load(filter);
            accounts = data.accounts();
            categories = data.categories();
            return data.transactions();
        };
    }

    @Override
    protected void loaded() {
        Long keepAccount = value(accountFilter);
        Long keepCategory = value(categoryFilter);
        accountFilter.removeAllItems();
        accountFilter.addItem(new Option<>(null, "All accounts"));
        categoryFilter.removeAllItems();
        categoryFilter.addItem(new Option<>(null, "All categories"));
        account.removeAllItems();
        for (AccountDto a : accounts) {
            accountFilter.addItem(new Option<>(a.id(), a.name()));
            account.addItem(new Option<>(a.id(), a.name()));
        }
        for (CategoryDto c : categories) {
            categoryFilter.addItem(new Option<>(c.id(), c.name()));
        }
        select(accountFilter, keepAccount);
        select(categoryFilter, keepCategory);
        fillCategories(category, value(type), null);

        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expenses = BigDecimal.ZERO;
        for (TransactionDto t : items()) {
            if (t.type() == TransactionType.income) {
                income = income.add(t.amount());
            } else {
                expenses = expenses.add(t.amount());
            }
        }
        setHeaderAction(Ui.flow(FlowLayout.RIGHT, 8,
                Ui.pill("In " + Formats.money(income), Theme.INCOME, Theme.INCOME_SOFT,
                        RemixiconAL.ARROW_RIGHT_UP_LINE),
                Ui.pill("Out " + Formats.money(expenses), Theme.EXPENSE, Theme.EXPENSE_SOFT,
                        RemixiconAL.ARROW_LEFT_DOWN_LINE)));
    }

    private void fillCategories(JComboBox<Option<Long>> combo, TransactionType kind, Long keep) {
        combo.removeAllItems();
        CategoryType wanted = kind == TransactionType.income ? CategoryType.income : CategoryType.expense;
        for (CategoryDto c : categories) {
            if (c.type() == wanted) {
                combo.addItem(new Option<>(c.id(), c.name()));
            }
        }
        select(combo, keep);
    }

    @Override
    protected JComponent form() {
        return fields(
                Ui.field("Type", type),
                Ui.row(10, Ui.field("Amount", amount), Ui.field("Date", date)),
                Ui.row(10, Ui.field("Account", account), Ui.field("Category", category)),
                Ui.field("Description", description),
                Ui.field("Tags", tags));
    }

    @Override
    protected void fill(TransactionDto t) {
        select(type, t.type());
        fillCategories(category, t.type(), t.categoryId());
        amount.setText(t.amount().toPlainString());
        date.setText(t.date().toString());
        select(account, t.accountId());
        description.setText(t.description() == null ? "" : t.description());
        tags.setText(t.tags() == null ? "" : String.join(", ", t.tags()));
    }

    @Override
    protected void resetForm() {
        type.setSelectedIndex(0);
        amount.setText("");
        date.setText(LocalDate.now().toString());
        if (account.getItemCount() > 0) {
            account.setSelectedIndex(0);
        }
        description.setText("");
        tags.setText("");
    }

    @Override
    protected Async.Call<?> saveCall(TransactionDto existing) throws ValidationException {
        TransactionDto t = controller.build(existing == null ? null : existing.id(), value(type), amount.getText(),
                date.getText(), value(account), value(category), description.getText(), tags.getText());
        pending = t;
        return () -> controller.save(t, false);
    }

    @Override
    protected boolean handleSaveError(Exception error, TransactionDto existing, JButton source) {
        if (!(error instanceof BudgetExceededException) || pending == null) {
            return false;
        }
        TransactionDto t = pending;
        String message = error.getMessage().replace(" Save it anyway?", "");
        if (Dialogs.confirm(this, message + "\n\nSave it anyway?")) {
            run(() -> controller.save(t, true), source, existing == null ? " added." : " updated.", existing);
        }
        return true;
    }

    @Override
    protected Async.Call<?> deleteCall(TransactionDto t) {
        return () -> {
            controller.delete(t.id());
            return null;
        };
    }

    @Override
    protected String describe(TransactionDto t) {
        return Formats.label(t.type()).toLowerCase() + " of " + Formats.money(t.amount()) + " on "
                + Formats.date(t.date());
    }
}
