package dev.frerot.moneylog.service.impl;

import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

import dev.frerot.moneylog.dao.BudgetDao;
import dev.frerot.moneylog.dao.CategoryDao;
import dev.frerot.moneylog.dao.TransactionDao;
import dev.frerot.moneylog.dao.UserDao;
import dev.frerot.moneylog.dto.BudgetDto;
import dev.frerot.moneylog.enums.CategoryType;
import dev.frerot.moneylog.exception.DuplicateRecordException;
import dev.frerot.moneylog.exception.RecordNotFoundException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.model.Budget;
import dev.frerot.moneylog.model.Category;
import dev.frerot.moneylog.model.User;
import dev.frerot.moneylog.service.BudgetService;
import dev.frerot.moneylog.util.DtoMapper;
import dev.frerot.moneylog.util.SessionManager;
import dev.frerot.moneylog.util.Validator;

public class BudgetServiceImpl extends UnicastRemoteObject implements BudgetService {

    private static final long serialVersionUID = 1L;

    private final transient BudgetDao budgetDao = new BudgetDao();
    private final transient CategoryDao categoryDao = new CategoryDao();
    private final transient TransactionDao transactionDao = new TransactionDao();
    private final transient UserDao userDao = new UserDao();

    public BudgetServiceImpl(int port) throws RemoteException {
        super(port);
    }

    @Override
    public List<BudgetDto> list(String token) throws UnauthorizedAccessException {
        SessionManager.UserSession session = SessionManager.require(token);
        return budgetDao.findByUser(session.userId()).stream()
                .map(budget -> toDto(session.userId(), budget))
                .toList();
    }

    @Override
    public BudgetDto create(String token, BudgetDto dto)
            throws UnauthorizedAccessException, ValidationException, DuplicateRecordException,
            RecordNotFoundException {
        SessionManager.UserSession session = SessionManager.require(token);
        Validator.required(dto, "Budget");
        Category category = findExpenseCategory(dto.categoryId());
        int month = Validator.month(dto.month());
        int year = Validator.year(dto.year());
        BigDecimal limit = Validator.amount(dto.limitAmount(), "Budget limit");

        if (budgetDao.findByUserCategoryMonth(session.userId(), category.getId(), month, year).isPresent()) {
            throw new DuplicateRecordException("You already have a '" + category.getName() + "' budget for "
                    + month + "/" + year);
        }

        User user = userDao.findById(session.userId())
                .orElseThrow(() -> new UnauthorizedAccessException("Your account no longer exists."));
        Budget budget = budgetDao.save(new Budget(user, category, month, year, limit));
        return toDto(session.userId(), budget);
    }

    @Override
    public BudgetDto update(String token, BudgetDto dto)
            throws UnauthorizedAccessException, ValidationException, DuplicateRecordException,
            RecordNotFoundException {
        SessionManager.UserSession session = SessionManager.require(token);
        Validator.required(dto, "Budget");
        Budget budget = findOwned(session, dto.id());
        Category category = findExpenseCategory(dto.categoryId());
        int month = Validator.month(dto.month());
        int year = Validator.year(dto.year());
        BigDecimal limit = Validator.amount(dto.limitAmount(), "Budget limit");

        boolean taken = budgetDao.findByUserCategoryMonth(session.userId(), category.getId(), month, year)
                .filter(other -> !other.getId().equals(budget.getId()))
                .isPresent();
        if (taken) {
            throw new DuplicateRecordException("You already have a '" + category.getName() + "' budget for "
                    + month + "/" + year);
        }

        budget.setCategory(category);
        budget.setMonth(month);
        budget.setYear(year);
        budget.setLimitAmount(limit);
        Budget saved = budgetDao.update(budget);
        saved.setCategory(category);
        return toDto(session.userId(), saved);
    }

    @Override
    public void delete(String token, Long budgetId) throws UnauthorizedAccessException, RecordNotFoundException {
        SessionManager.UserSession session = SessionManager.require(token);
        budgetDao.delete(findOwned(session, budgetId).getId());
    }

    private BudgetDto toDto(Long userId, Budget budget) {
        BigDecimal spent = transactionDao.sumExpenses(userId, budget.getCategory().getId(),
                budget.getMonth(), budget.getYear());
        return DtoMapper.toDto(budget, spent);
    }

    private Category findExpenseCategory(Long categoryId) throws ValidationException, RecordNotFoundException {
        Category category = categoryDao.findById(Validator.required(categoryId, "Category"))
                .orElseThrow(() -> new RecordNotFoundException("Category not found"));
        if (category.getType() != CategoryType.expense) {
            throw new ValidationException("Budgets can only be set on expense categories");
        }
        return category;
    }

    private Budget findOwned(SessionManager.UserSession session, Long budgetId) throws RecordNotFoundException {
        if (budgetId == null) {
            throw new RecordNotFoundException("Budget not found");
        }
        return budgetDao.findById(budgetId)
                .filter(budget -> budget.getUser().getId().equals(session.userId()))
                .orElseThrow(() -> new RecordNotFoundException("Budget not found"));
    }
}
