package dev.frerot.moneylog.service;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.exception.DuplicateRecordException;
import dev.frerot.moneylog.exception.RecordNotFoundException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;

public interface AccountService extends Remote {

    List<AccountDto> list(String token) throws RemoteException, UnauthorizedAccessException;

    AccountDto create(String token, AccountDto account)
            throws RemoteException, UnauthorizedAccessException, ValidationException, DuplicateRecordException;

    AccountDto update(String token, AccountDto account)
            throws RemoteException, UnauthorizedAccessException, ValidationException, DuplicateRecordException,
            RecordNotFoundException;

    void delete(String token, Long accountId)
            throws RemoteException, UnauthorizedAccessException, RecordNotFoundException, ValidationException;
}
