package dev.frerot.moneylog.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.frerot.moneylog.dao.AccountDao;
import dev.frerot.moneylog.dao.BudgetDao;
import dev.frerot.moneylog.dao.CategoryDao;
import dev.frerot.moneylog.dao.TagDao;
import dev.frerot.moneylog.dao.TransactionDao;
import dev.frerot.moneylog.dao.UserDao;
import dev.frerot.moneylog.dto.TransactionDto;
import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.exception.BudgetExceededException;
import dev.frerot.moneylog.exception.InsufficientBalanceException;
import dev.frerot.moneylog.exception.RecordNotFoundException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.messaging.NotificationEvent;
import dev.frerot.moneylog.messaging.NotificationProducer;
import dev.frerot.moneylog.model.Account;
import dev.frerot.moneylog.model.Budget;
import dev.frerot.moneylog.model.Category;
import dev.frerot.moneylog.model.Tag;
import dev.frerot.moneylog.model.Transaction;
import dev.frerot.moneylog.service.TransactionService;
import dev.frerot.moneylog.util.DtoMapper;
import dev.frerot.moneylog.util.SessionManager;
import dev.frerot.moneylog.util.Validator;

public class TransactionServiceImpl extends UnicastRemoteObject implements TransactionService {

    private static final long serialVersionUID = 1L;
    private static final int MAX_TAGS = 10;
    private static final BigDecimal ALERT_RATIO = new BigDecimal("0.80");
    private static final Logger log = LoggerFactory.getLogger(TransactionServiceImpl.class);

    private final transient TransactionDao transactionDao = new TransactionDao();
    private final transient AccountDao accountDao = new AccountDao();
    private final transient CategoryDao categoryDao = new CategoryDao();
    private final transient BudgetDao budgetDao = new BudgetDao();
    private final transient TagDao tagDao = new TagDao();
    private final transient UserDao userDao = new UserDao();

    public TransactionServiceImpl(int port) throws RemoteException {
        super(port);
    }

    @Override
    public List<TransactionDto> list(String token) throws UnauthorizedAccessException {
        SessionManager.UserSession session = SessionManager.require(token);
        return transactionDao.findByUser(session.userId()).stream().map(DtoMapper::toDto).toList();
    }

    @Override
    public List<TransactionDto> search(String token, LocalDate from, LocalDate to, Long accountId,
            Long categoryId, String tag) throws UnauthorizedAccessException, ValidationException {
        SessionManager.UserSession session = SessionManager.require(token);
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("'From' date must be before 'To' date");
        }
        Long tagId = null;
        if (tag != null && !tag.isBlank()) {
            Optional<Tag> found = tagDao.findByName(tag);
            if (found.isEmpty()) {
                return List.of();
            }
            tagId = found.get().getId();
        }
        return transactionDao.search(session.userId(), from, to, accountId, categoryId, tagId).stream()
                .map(DtoMapper::toDto)
                .toList();
    }

    @Override
    public TransactionDto create(String token, TransactionDto dto, boolean force)
            throws UnauthorizedAccessException, ValidationException, RecordNotFoundException,
            InsufficientBalanceException, BudgetExceededException {
        SessionManager.UserSession session = SessionManager.require(token);
        Transaction draft = validate(session, dto);

        checkBalances(Map.of(draft.getAccount().getId(), draft.getAccount()), null, draft);
        if (draft.getType() == TransactionType.expense) {
            checkBudget(session.userId(), draft, BigDecimal.ZERO, force);
        }

        draft.setTags(resolveTags(dto.tags()));
        Transaction saved = transactionDao.save(draft);
        if (saved.getType() == TransactionType.expense) {
            alertIfBudgetCrossed(session.userId(), saved, saved.getAmount());
        }
        return DtoMapper.toDto(saved);
    }

    @Override
    public TransactionDto update(String token, TransactionDto dto, boolean force)
            throws UnauthorizedAccessException, ValidationException, RecordNotFoundException,
            InsufficientBalanceException, BudgetExceededException {
        SessionManager.UserSession session = SessionManager.require(token);
        Validator.required(dto, "Transaction");
        Transaction existing = findOwned(session, Validator.required(dto.id(), "Transaction"));
        Transaction draft = validate(session, dto);

        Map<Long, Account> accounts = new LinkedHashMap<>();
        accounts.put(existing.getAccount().getId(), existing.getAccount());
        accounts.put(draft.getAccount().getId(), draft.getAccount());
        checkBalances(accounts, existing, draft);

        BigDecimal alreadyCounted = BigDecimal.ZERO;
        if (draft.getType() == TransactionType.expense) {
            boolean sameBudget = existing.getType() == TransactionType.expense
                    && existing.getCategory().getId().equals(draft.getCategory().getId())
                    && existing.getDate().getYear() == draft.getDate().getYear()
                    && existing.getDate().getMonthValue() == draft.getDate().getMonthValue();
            alreadyCounted = sameBudget ? existing.getAmount() : BigDecimal.ZERO;
            checkBudget(session.userId(), draft, alreadyCounted, force);
        }

        draft.setId(existing.getId());
        draft.setTags(resolveTags(dto.tags()));
        Transaction saved = transactionDao.update(draft);
        if (saved.getType() == TransactionType.expense) {
            alertIfBudgetCrossed(session.userId(), saved, saved.getAmount().subtract(alreadyCounted));
        }
        return DtoMapper.toDto(saved);
    }

    @Override
    public void delete(String token, Long transactionId)
            throws UnauthorizedAccessException, RecordNotFoundException, InsufficientBalanceException {
        SessionManager.UserSession session = SessionManager.require(token);
        Transaction existing = findOwned(session, transactionId);
        checkBalances(Map.of(existing.getAccount().getId(), existing.getAccount()), existing, null);
        transactionDao.delete(existing.getId());
    }

    @Override
    public List<String> listTags(String token) throws UnauthorizedAccessException {
        SessionManager.require(token);
        return tagDao.findAll().stream().map(Tag::getName).toList();
    }

    private Transaction validate(SessionManager.UserSession session, TransactionDto dto)
            throws ValidationException, RecordNotFoundException {
        Validator.required(dto, "Transaction");
        BigDecimal amount = Validator.amount(dto.amount(), "Amount");
        TransactionType type = Validator.required(dto.type(), "Transaction type");
        LocalDate date = Validator.notFuture(dto.date(), "Date");
        String description = Validator.maxLength(dto.description(), 255, "Description");
        Long accountId = Validator.required(dto.accountId(), "Account");
        Long categoryId = Validator.required(dto.categoryId(), "Category");
        validateTags(dto.tags());

        Account account = accountDao.findById(accountId)
                .filter(found -> found.getOwner().getId().equals(session.userId()))
                .orElseThrow(() -> new RecordNotFoundException("Account not found"));
        Category category = categoryDao.findById(categoryId)
                .orElseThrow(() -> new RecordNotFoundException("Category not found"));

        if (!category.getType().name().equals(type.name())) {
            throw new ValidationException("An " + type + " must use an " + type + " category. '"
                    + category.getName() + "' is an " + category.getType() + " category.");
        }
        return new Transaction(amount, type, date, description, account, category);
    }

    private void validateTags(List<String> tags) throws ValidationException {
        if (tags == null) {
            return;
        }
        if (tags.size() > MAX_TAGS) {
            throw new ValidationException("A transaction can have at most " + MAX_TAGS + " tags");
        }
        for (String tag : tags) {
            Validator.maxLength(Validator.required(tag, "Tag"), 50, "Tag");
        }
    }

    private Set<Tag> resolveTags(List<String> names) {
        Set<Tag> tags = new HashSet<>();
        if (names == null) {
            return tags;
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String name : names) {
            unique.add(name.trim().toLowerCase());
        }
        for (String name : unique) {
            tags.add(tagDao.findOrCreate(name));
        }
        return tags;
    }

    private void checkBalances(Map<Long, Account> accounts, Transaction removed, Transaction added)
            throws InsufficientBalanceException {
        for (Account account : accounts.values()) {
            BigDecimal balance = account.getBalance();
            if (removed != null && removed.getAccount().getId().equals(account.getId())) {
                balance = balance.subtract(TransactionDao.signedAmount(removed));
            }
            if (added != null && added.getAccount().getId().equals(account.getId())) {
                balance = balance.add(TransactionDao.signedAmount(added));
            }
            if (balance.signum() < 0) {
                throw new InsufficientBalanceException("Not enough money in '" + account.getName()
                        + "'. Balance: " + account.getBalance() + ". This would leave it at " + balance + ".");
            }
        }
    }

    private void checkBudget(Long userId, Transaction draft, BigDecimal alreadyCounted, boolean force)
            throws BudgetExceededException {
        int month = draft.getDate().getMonthValue();
        int year = draft.getDate().getYear();
        Optional<Budget> budget = budgetDao.findByUserCategoryMonth(userId, draft.getCategory().getId(), month, year);
        if (budget.isEmpty() || force) {
            return;
        }
        BigDecimal limit = budget.get().getLimitAmount();
        BigDecimal spent = transactionDao.sumExpenses(userId, draft.getCategory().getId(), month, year)
                .subtract(alreadyCounted);
        BigDecimal after = spent.add(draft.getAmount());
        if (after.compareTo(limit) > 0) {
            throw new BudgetExceededException("This expense goes over your '" + draft.getCategory().getName()
                    + "' budget for " + month + "/" + year + ": limit " + limit + ", already spent " + spent
                    + ", after this " + after + ". Save it anyway?");
        }
    }

    private void alertIfBudgetCrossed(Long userId, Transaction saved, BigDecimal addedAmount) {
        try {
            int month = saved.getDate().getMonthValue();
            int year = saved.getDate().getYear();
            Optional<Budget> budget = budgetDao.findByUserCategoryMonth(userId, saved.getCategory().getId(),
                    month, year);
            if (budget.isEmpty() || addedAmount.signum() <= 0) {
                return;
            }
            BigDecimal limit = budget.get().getLimitAmount();
            BigDecimal warningAt = limit.multiply(ALERT_RATIO).setScale(2, RoundingMode.HALF_UP);
            BigDecimal after = transactionDao.sumExpenses(userId, saved.getCategory().getId(), month, year);
            BigDecimal before = after.subtract(addedAmount);
            String category = saved.getCategory().getName();

            String subject;
            String message;
            if (before.compareTo(limit) <= 0 && after.compareTo(limit) > 0) {
                subject = "Budget exceeded: " + category;
                message = "You have spent " + after + " of your " + limit + " '" + category + "' budget for "
                        + month + "/" + year + ". You are " + after.subtract(limit) + " over the limit.";
            } else if (before.compareTo(warningAt) < 0 && after.compareTo(warningAt) >= 0) {
                int percent = after.multiply(BigDecimal.valueOf(100)).divide(limit, 0, RoundingMode.DOWN).intValue();
                subject = "Budget alert: " + category + " at " + percent + "%";
                message = "You have spent " + after + " of your " + limit + " '" + category + "' budget for "
                        + month + "/" + year + " (" + percent + "%). " + limit.subtract(after) + " left.";
            } else {
                return;
            }

            userDao.findById(userId).ifPresent(user -> NotificationProducer.publish(NotificationEvent.budgetAlert(
                    user.getEmail(), user.getUsername(),
                    user.getProfile() == null ? null : user.getProfile().getFullName(), subject, message)));
        } catch (RuntimeException e) {
            log.warn("Budget alert check failed: {}", e.getMessage());
        }
    }

    private Transaction findOwned(SessionManager.UserSession session, Long transactionId)
            throws RecordNotFoundException {
        if (transactionId == null) {
            throw new RecordNotFoundException("Transaction not found");
        }
        return transactionDao.findById(transactionId)
                .filter(found -> found.getAccount().getOwner().getId().equals(session.userId()))
                .orElseThrow(() -> new RecordNotFoundException("Transaction not found"));
    }
}
