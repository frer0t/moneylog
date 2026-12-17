package dev.frerot.moneylog.controller;

import java.util.List;

import dev.frerot.moneylog.dto.BudgetDto;
import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.enums.CategoryType;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.util.ServerConnection;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.UiValidator;

public class BudgetController {

    public record Data(List<BudgetDto> budgets, List<CategoryDto> categories) {
    }

    public Data load() throws Exception {
        String token = Session.token();
        return new Data(ServerConnection.budgets().list(token),
                ServerConnection.categories().listByType(token, CategoryType.expense));
    }

    public BudgetDto build(Long id, Long categoryId, Integer month, Integer year, String limit)
            throws ValidationException {
        return new BudgetDto(id,
                UiValidator.required(categoryId, "Category"), null,
                UiValidator.required(month, "Month"),
                UiValidator.required(year, "Year"),
                UiValidator.amount(limit, "Budget limit"),
                null, null, null);
    }

    public BudgetDto save(BudgetDto budget) throws Exception {
        return budget.id() == null
                ? ServerConnection.budgets().create(Session.token(), budget)
                : ServerConnection.budgets().update(Session.token(), budget);
    }

    public void delete(Long id) throws Exception {
        ServerConnection.budgets().delete(Session.token(), id);
    }
}
