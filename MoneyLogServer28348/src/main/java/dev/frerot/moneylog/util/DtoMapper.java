package dev.frerot.moneylog.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.dto.BudgetDto;
import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.dto.TransactionDto;
import dev.frerot.moneylog.dto.UserDto;
import dev.frerot.moneylog.enums.BudgetStatus;
import dev.frerot.moneylog.model.Account;
import dev.frerot.moneylog.model.Budget;
import dev.frerot.moneylog.model.Category;
import dev.frerot.moneylog.model.Tag;
import dev.frerot.moneylog.model.Transaction;
import dev.frerot.moneylog.model.User;
import dev.frerot.moneylog.model.UserProfile;

public final class DtoMapper {

    private static final BigDecimal WARNING_RATIO = new BigDecimal("0.80");

    private DtoMapper() {
    }

    public static UserDto toDto(User user) {
        UserProfile profile = user.getProfile();
        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt(),
                profile == null ? null : profile.getFullName(),
                profile == null ? null : profile.getPhone(),
                profile == null ? null : profile.getCurrency(),
                profile == null ? null : profile.getMonthlyIncome());
    }

    public static AccountDto toDto(Account account) {
        return new AccountDto(account.getId(), account.getName(), account.getType(), account.getBalance());
    }

    public static CategoryDto toDto(Category category) {
        return new CategoryDto(category.getId(), category.getName(), category.getType(), category.getIcon());
    }

    public static TransactionDto toDto(Transaction transaction) {
        return new TransactionDto(
                transaction.getId(),
                transaction.getAmount(),
                transaction.getType(),
                transaction.getDate(),
                transaction.getDescription(),
                transaction.getAccount().getId(),
                transaction.getAccount().getName(),
                transaction.getCategory().getId(),
                transaction.getCategory().getName(),
                transaction.getTags().stream().map(Tag::getName).sorted().toList());
    }

    public static BudgetDto toDto(Budget budget, BigDecimal spent) {
        BigDecimal limit = budget.getLimitAmount();
        BigDecimal remaining = limit.subtract(spent);
        BudgetStatus status;
        if (spent.compareTo(limit) > 0) {
            status = BudgetStatus.exceeded;
        } else if (spent.compareTo(limit.multiply(WARNING_RATIO).setScale(2, RoundingMode.HALF_UP)) >= 0) {
            status = BudgetStatus.warning;
        } else {
            status = BudgetStatus.ok;
        }
        return new BudgetDto(
                budget.getId(),
                budget.getCategory().getId(),
                budget.getCategory().getName(),
                budget.getMonth(),
                budget.getYear(),
                limit,
                spent,
                remaining,
                status);
    }
}
