package dev.frerot.moneylog.controller;

import java.util.List;

import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.enums.CategoryType;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.util.ServerConnection;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.UiValidator;

public class CategoryController {

    public List<CategoryDto> list() throws Exception {
        return ServerConnection.categories().list(Session.token());
    }

    public CategoryDto build(Long id, String name, CategoryType type, String icon) throws ValidationException {
        return new CategoryDto(id,
                UiValidator.text(name, 50, "Category name"),
                UiValidator.required(type, "Category type"),
                UiValidator.optional(icon, 50, "Icon"));
    }

    public CategoryDto save(CategoryDto category) throws Exception {
        return category.id() == null
                ? ServerConnection.categories().create(Session.token(), category)
                : ServerConnection.categories().update(Session.token(), category);
    }

    public void delete(Long id) throws Exception {
        ServerConnection.categories().delete(Session.token(), id);
    }
}
