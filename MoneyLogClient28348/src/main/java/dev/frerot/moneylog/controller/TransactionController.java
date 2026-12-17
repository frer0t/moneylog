package dev.frerot.moneylog.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.dto.TransactionDto;
import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.util.ServerConnection;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.UiValidator;

public class TransactionController {

    private static final int MAX_TAGS = 10;

    public record Filter(LocalDate from, LocalDate to, Long accountId, Long categoryId) {
    }

    public record Data(List<TransactionDto> transactions, List<AccountDto> accounts, List<CategoryDto> categories) {
    }

    public Filter filter(String from, String to, Long accountId, Long categoryId) throws ValidationException {
        LocalDate start = UiValidator.optionalDate(from, "From date");
        LocalDate end = UiValidator.optionalDate(to, "To date");
        UiValidator.dateRange(start, end);
        return new Filter(start, end, accountId, categoryId);
    }

    public Data load(Filter filter) throws Exception {
        String token = Session.token();
        List<TransactionDto> transactions = ServerConnection.transactions()
                .search(token, filter.from(), filter.to(), filter.accountId(), filter.categoryId(), null);
        return new Data(transactions, ServerConnection.accounts().list(token),
                ServerConnection.categories().list(token));
    }

    public TransactionDto build(Long id, TransactionType type, String amount, String date, Long accountId,
            Long categoryId, String description, String tags) throws ValidationException {
        return new TransactionDto(id,
                UiValidator.amount(amount, "Amount"),
                UiValidator.required(type, "Type"),
                UiValidator.notFuture(UiValidator.date(date, "Date"), "Date"),
                UiValidator.optional(description, 255, "Description"),
                UiValidator.required(accountId, "Account"), null,
                UiValidator.required(categoryId, "Category"), null,
                tags(tags));
    }

    private static List<String> tags(String text) throws ValidationException {
        Set<String> tags = new LinkedHashSet<>();
        if (text != null) {
            for (String part : text.split(",")) {
                String tag = part.trim().toLowerCase();
                if (!tag.isEmpty()) {
                    if (tag.length() > 50) {
                        throw new ValidationException("Each tag must be at most 50 characters");
                    }
                    tags.add(tag);
                }
            }
        }
        if (tags.size() > MAX_TAGS) {
            throw new ValidationException("A transaction can have at most " + MAX_TAGS + " tags");
        }
        return new ArrayList<>(tags);
    }

    public TransactionDto save(TransactionDto transaction, boolean force) throws Exception {
        return transaction.id() == null
                ? ServerConnection.transactions().create(Session.token(), transaction, force)
                : ServerConnection.transactions().update(Session.token(), transaction, force);
    }

    public void delete(Long id) throws Exception {
        ServerConnection.transactions().delete(Session.token(), id);
    }
}
