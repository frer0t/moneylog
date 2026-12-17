package dev.frerot.moneylog.view;

import java.math.BigDecimal;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTextField;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;

import dev.frerot.moneylog.controller.AccountController;
import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.enums.AccountType;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.Option;
import dev.frerot.moneylog.view.component.Ui;

public class AccountFrame extends CrudFrame<AccountDto> {

    private final AccountController controller = new AccountController();
    private final JTextField name = Ui.textField("e.g. Bank of Kigali", RemixiconMZ.WALLET_3_LINE);
    private final JComboBox<Option<AccountType>> type = Ui.combo();
    private final JTextField balance = Ui.textField("0.00", RemixiconAL.COINS_LINE);
    private final JLabel balanceHint = Ui.muted("");

    public AccountFrame() {
        super(Page.ACCOUNTS, "Accounts", "Your bank, mobile money and cash accounts", "account");
        for (AccountType value : AccountType.values()) {
            type.addItem(new Option<>(value, Formats.label(value)));
        }
        start();
    }

    @Override
    protected Column[] columns() {
        return new Column[] {
                new Column("Name", 260, Kind.ICON_TEXT),
                new Column("Type", 150, Kind.STATUS),
                new Column("Balance", 170, Kind.MONEY) };
    }

    @Override
    protected Object[] row(AccountDto account) {
        return new Object[] { new IconText(icon(account.type()), account.name()), status(account.type()),
                account.balance() };
    }

    private static Ikon icon(AccountType type) {
        return switch (type) {
            case bank -> RemixiconAL.BANK_LINE;
            case mobile_money -> RemixiconMZ.SMARTPHONE_LINE;
            case cash -> RemixiconAL.COINS_LINE;
        };
    }

    static Status status(AccountType type) {
        return switch (type) {
            case bank -> new Status("Bank", Theme.PRIMARY, Theme.PRIMARY_SOFT);
            case mobile_money -> new Status("Mobile money", Theme.WARNING, Theme.WARNING_SOFT);
            case cash -> new Status("Cash", Theme.INCOME, Theme.INCOME_SOFT);
        };
    }

    @Override
    protected Async.Call<List<AccountDto>> fetchCall() {
        return controller::list;
    }

    @Override
    protected void loaded() {
        BigDecimal total = items().stream().map(AccountDto::balance).reduce(BigDecimal.ZERO, BigDecimal::add);
        setHeaderAction(Ui.pill("Total " + Formats.money(total), Theme.PRIMARY, Theme.PRIMARY_SOFT,
                RemixiconMZ.WALLET_3_LINE));
    }

    @Override
    protected JComponent form() {
        return fields(
                Ui.field("Account name", name),
                Ui.field("Type", type),
                Ui.field("Opening balance", balance),
                balanceHint);
    }

    @Override
    protected void fill(AccountDto account) {
        name.setText(account.name());
        select(type, account.type());
        balance.setText(Formats.number(account.balance()));
        balance.setEnabled(false);
        balanceHint.setText("The balance changes only through transactions.");
    }

    @Override
    protected void resetForm() {
        name.setText("");
        type.setSelectedIndex(0);
        balance.setText("");
        balance.setEnabled(true);
        balanceHint.setText("Optional. Leave it empty to start at zero.");
    }

    @Override
    protected Async.Call<?> saveCall(AccountDto existing) throws ValidationException {
        AccountDto account = controller.build(existing == null ? null : existing.id(), name.getText(), value(type),
                balance.getText());
        return () -> controller.save(account);
    }

    @Override
    protected Async.Call<?> deleteCall(AccountDto account) {
        return () -> {
            controller.delete(account.id());
            return null;
        };
    }

    @Override
    protected String describe(AccountDto account) {
        return "'" + account.name() + "'";
    }
}
