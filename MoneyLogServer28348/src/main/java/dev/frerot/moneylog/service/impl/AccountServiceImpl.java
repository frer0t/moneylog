package dev.frerot.moneylog.service.impl;

import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

import dev.frerot.moneylog.dao.AccountDao;
import dev.frerot.moneylog.dao.UserDao;
import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.enums.AccountType;
import dev.frerot.moneylog.exception.DuplicateRecordException;
import dev.frerot.moneylog.exception.RecordNotFoundException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.model.Account;
import dev.frerot.moneylog.model.User;
import dev.frerot.moneylog.service.AccountService;
import dev.frerot.moneylog.util.DtoMapper;
import dev.frerot.moneylog.util.SessionManager;
import dev.frerot.moneylog.util.Validator;

public class AccountServiceImpl extends UnicastRemoteObject implements AccountService {

    private static final long serialVersionUID = 1L;

    private final transient AccountDao accountDao = new AccountDao();
    private final transient UserDao userDao = new UserDao();

    public AccountServiceImpl(int port) throws RemoteException {
        super(port);
    }

    @Override
    public List<AccountDto> list(String token) throws UnauthorizedAccessException {
        SessionManager.UserSession session = SessionManager.require(token);
        return accountDao.findByOwner(session.userId()).stream().map(DtoMapper::toDto).toList();
    }

    @Override
    public AccountDto create(String token, AccountDto dto)
            throws UnauthorizedAccessException, ValidationException, DuplicateRecordException {
        SessionManager.UserSession session = SessionManager.require(token);
        Validator.required(dto, "Account");
        String name = Validator.maxLength(Validator.required(dto.name(), "Account name"), 50, "Account name");
        AccountType type = Validator.required(dto.type(), "Account type");
        BigDecimal balance = dto.balance() == null
                ? BigDecimal.ZERO.setScale(2)
                : Validator.nonNegativeAmount(dto.balance(), "Opening balance");

        if (accountDao.findByOwnerAndName(session.userId(), name).isPresent()) {
            throw new DuplicateRecordException("You already have an account named '" + name + "'");
        }

        User owner = userDao.findById(session.userId())
                .orElseThrow(() -> new UnauthorizedAccessException("Your account no longer exists."));
        return DtoMapper.toDto(accountDao.save(new Account(name, type, balance, owner)));
    }

    @Override
    public AccountDto update(String token, AccountDto dto)
            throws UnauthorizedAccessException, ValidationException, DuplicateRecordException,
            RecordNotFoundException {
        SessionManager.UserSession session = SessionManager.require(token);
        Validator.required(dto, "Account");
        Account account = findOwned(session, Validator.required(dto.id(), "Account"));
        String name = Validator.maxLength(Validator.required(dto.name(), "Account name"), 50, "Account name");
        AccountType type = Validator.required(dto.type(), "Account type");

        boolean nameTaken = accountDao.findByOwnerAndName(session.userId(), name)
                .filter(other -> !other.getId().equals(account.getId()))
                .isPresent();
        if (nameTaken) {
            throw new DuplicateRecordException("You already have an account named '" + name + "'");
        }

        account.setName(name);
        account.setType(type);
        return DtoMapper.toDto(accountDao.update(account));
    }

    @Override
    public void delete(String token, Long accountId)
            throws UnauthorizedAccessException, RecordNotFoundException, ValidationException {
        SessionManager.UserSession session = SessionManager.require(token);
        Account account = findOwned(session, Validator.required(accountId, "Account"));

        long transactions = accountDao.countTransactions(account.getId());
        if (transactions > 0) {
            throw new ValidationException("'" + account.getName() + "' still has " + transactions
                    + " transaction(s). Delete them before deleting the account.");
        }
        if (account.getBalance().signum() != 0) {
            throw new ValidationException("'" + account.getName() + "' still has a balance of "
                    + account.getBalance() + ". The balance must be zero before deleting.");
        }
        accountDao.delete(account.getId());
    }

    private Account findOwned(SessionManager.UserSession session, Long accountId) throws RecordNotFoundException {
        return accountDao.findById(accountId)
                .filter(account -> account.getOwner().getId().equals(session.userId()))
                .orElseThrow(() -> new RecordNotFoundException("Account not found"));
    }
}
