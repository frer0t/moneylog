package dev.frerot.moneylog.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

import dev.frerot.moneylog.dao.CategoryDao;
import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.enums.CategoryType;
import dev.frerot.moneylog.exception.DuplicateRecordException;
import dev.frerot.moneylog.exception.RecordNotFoundException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.model.Category;
import dev.frerot.moneylog.service.CategoryService;
import dev.frerot.moneylog.util.DtoMapper;
import dev.frerot.moneylog.util.SessionManager;
import dev.frerot.moneylog.util.Validator;

public class CategoryServiceImpl extends UnicastRemoteObject implements CategoryService {

    private static final long serialVersionUID = 1L;

    private final transient CategoryDao categoryDao = new CategoryDao();

    public CategoryServiceImpl(int port) throws RemoteException {
        super(port);
    }

    @Override
    public List<CategoryDto> list(String token) throws UnauthorizedAccessException {
        SessionManager.require(token);
        return categoryDao.findAll().stream().map(DtoMapper::toDto).toList();
    }

    @Override
    public List<CategoryDto> listByType(String token, CategoryType type)
            throws UnauthorizedAccessException, ValidationException {
        SessionManager.require(token);
        return categoryDao.findByType(Validator.required(type, "Category type")).stream()
                .map(DtoMapper::toDto)
                .toList();
    }

    @Override
    public CategoryDto create(String token, CategoryDto dto)
            throws UnauthorizedAccessException, ValidationException, DuplicateRecordException {
        SessionManager.requireAdmin(token);
        Validator.required(dto, "Category");
        String name = Validator.maxLength(Validator.required(dto.name(), "Category name"), 50, "Category name");
        CategoryType type = Validator.required(dto.type(), "Category type");
        String icon = Validator.maxLength(dto.icon(), 50, "Icon");

        if (categoryDao.findByName(name).isPresent()) {
            throw new DuplicateRecordException("A category named '" + name + "' already exists");
        }
        return DtoMapper.toDto(categoryDao.save(new Category(name, type, icon)));
    }

    @Override
    public CategoryDto update(String token, CategoryDto dto)
            throws UnauthorizedAccessException, ValidationException, DuplicateRecordException,
            RecordNotFoundException {
        SessionManager.requireAdmin(token);
        Validator.required(dto, "Category");
        Category category = findCategory(Validator.required(dto.id(), "Category"));
        String name = Validator.maxLength(Validator.required(dto.name(), "Category name"), 50, "Category name");
        CategoryType type = Validator.required(dto.type(), "Category type");
        String icon = Validator.maxLength(dto.icon(), 50, "Icon");

        boolean nameTaken = categoryDao.findByName(name)
                .filter(other -> !other.getId().equals(category.getId()))
                .isPresent();
        if (nameTaken) {
            throw new DuplicateRecordException("A category named '" + name + "' already exists");
        }
        if (type != category.getType() && categoryDao.countTransactions(category.getId()) > 0) {
            throw new ValidationException("You can't change the type of a category that already has transactions");
        }

        category.setName(name);
        category.setType(type);
        category.setIcon(icon);
        return DtoMapper.toDto(categoryDao.update(category));
    }

    @Override
    public void delete(String token, Long categoryId)
            throws UnauthorizedAccessException, RecordNotFoundException, ValidationException {
        SessionManager.requireAdmin(token);
        Category category = findCategory(Validator.required(categoryId, "Category"));

        long transactions = categoryDao.countTransactions(category.getId());
        long budgets = categoryDao.countBudgets(category.getId());
        if (transactions > 0 || budgets > 0) {
            throw new ValidationException("'" + category.getName() + "' is used by " + transactions
                    + " transaction(s) and " + budgets + " budget(s), so it can't be deleted");
        }
        categoryDao.delete(category.getId());
    }

    private Category findCategory(Long categoryId) throws RecordNotFoundException {
        return categoryDao.findById(categoryId).orElseThrow(() -> new RecordNotFoundException("Category not found"));
    }
}
