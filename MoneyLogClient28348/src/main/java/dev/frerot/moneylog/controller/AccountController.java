package dev.frerot.moneylog.controller;

import java.util.List;

import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.enums.AccountType;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.util.ServerConnection;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.UiValidator;

public class AccountController {

    public List<AccountDto> list() throws Exception {
        return ServerConnection.accounts().list(Session.token());
    }

    public AccountDto build(Long id, String name, AccountType type, String openingBalance)
            throws ValidationException {
        return new AccountDto(id,
                UiValidator.text(name, 50, "Account name"),
                UiValidator.required(type, "Account type"),
                id == null ? UiValidator.optionalAmount(openingBalance, "Opening balance") : null);
    }

    public AccountDto save(AccountDto account) throws Exception {
        return account.id() == null
                ? ServerConnection.accounts().create(Session.token(), account)
                : ServerConnection.accounts().update(Session.token(), account);
    }

    public void delete(Long id) throws Exception {
        ServerConnection.accounts().delete(Session.token(), id);
    }
}
