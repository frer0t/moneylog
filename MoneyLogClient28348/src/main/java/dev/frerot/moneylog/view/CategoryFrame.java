package dev.frerot.moneylog.view;

import java.awt.Component;
import java.util.List;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextField;

import org.kordamp.ikonli.remixicon.RemixiconMZ;

import dev.frerot.moneylog.controller.CategoryController;
import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.enums.CategoryType;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.CategoryIcons;
import dev.frerot.moneylog.view.component.Option;
import dev.frerot.moneylog.view.component.Ui;

public class CategoryFrame extends CrudFrame<CategoryDto> {

    private final CategoryController controller = new CategoryController();
    private final JTextField name = Ui.textField("e.g. Groceries", RemixiconMZ.PRICE_TAG_3_LINE);
    private final JComboBox<Option<CategoryType>> type = Ui.combo();
    private final JComboBox<Option<String>> icon = Ui.combo();

    public CategoryFrame() {
        super(Page.CATEGORIES, "Categories", "Group your income and expenses", "category");
        type.addItem(new Option<>(CategoryType.expense, "Expense"));
        type.addItem(new Option<>(CategoryType.income, "Income"));
        for (String key : CategoryIcons.keys()) {
            icon.addItem(new Option<>(key, Character.toUpperCase(key.charAt(0)) + key.substring(1)));
        }
        icon.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                    boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof Option<?> option) {
                    label.setIcon(Ui.icon(CategoryIcons.of((String) option.value()), 16, Theme.TEXT));
                    label.setIconTextGap(10);
                }
                return label;
            }
        });
        start();
    }

    @Override
    protected boolean editable() {
        return Session.isAdmin();
    }

    @Override
    protected String readOnlyMessage() {
        return "Categories are shared by everyone and managed by an administrator. "
                + "Ask an admin if you need a new one.";
    }

    @Override
    protected Column[] columns() {
        return new Column[] {
                new Column("Name", 300, Kind.ICON_TEXT),
                new Column("Type", 160, Kind.STATUS) };
    }

    @Override
    protected Object[] row(CategoryDto category) {
        boolean income = category.type() == CategoryType.income;
        return new Object[] { new IconText(CategoryIcons.of(category.icon()), category.name()),
                new Status(income ? "Income" : "Expense", income ? Theme.INCOME : Theme.EXPENSE,
                        income ? Theme.INCOME_SOFT : Theme.EXPENSE_SOFT) };
    }

    @Override
    protected Async.Call<List<CategoryDto>> fetchCall() {
        return controller::list;
    }

    @Override
    protected JComponent form() {
        return fields(Ui.field("Category name", name), Ui.field("Type", type), Ui.field("Icon", icon));
    }

    @Override
    protected void fill(CategoryDto category) {
        name.setText(category.name());
        select(type, category.type());
        select(icon, category.icon() == null ? "other" : category.icon());
    }

    @Override
    protected void resetForm() {
        name.setText("");
        type.setSelectedIndex(0);
        select(icon, "other");
    }

    @Override
    protected Async.Call<?> saveCall(CategoryDto existing) throws ValidationException {
        CategoryDto category = controller.build(existing == null ? null : existing.id(), name.getText(),
                value(type), value(icon));
        return () -> controller.save(category);
    }

    @Override
    protected Async.Call<?> deleteCall(CategoryDto category) {
        return () -> {
            controller.delete(category.id());
            return null;
        };
    }

    @Override
    protected String describe(CategoryDto category) {
        return "'" + category.name() + "'";
    }
}
