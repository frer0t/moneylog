package dev.frerot.moneylog.service;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

import dev.frerot.moneylog.dto.TransactionDto;
import dev.frerot.moneylog.exception.BudgetExceededException;
import dev.frerot.moneylog.exception.InsufficientBalanceException;
import dev.frerot.moneylog.exception.RecordNotFoundException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;

public interface TransactionService extends Remote {

    List<TransactionDto> list(String token) throws RemoteException, UnauthorizedAccessException;

    List<TransactionDto> search(String token, LocalDate from, LocalDate to, Long accountId, Long categoryId, String tag)
            throws RemoteException, UnauthorizedAccessException, ValidationException;

    TransactionDto create(String token, TransactionDto transaction, boolean force)
            throws RemoteException, UnauthorizedAccessException, ValidationException, RecordNotFoundException,
            InsufficientBalanceException, BudgetExceededException;

    TransactionDto update(String token, TransactionDto transaction, boolean force)
            throws RemoteException, UnauthorizedAccessException, ValidationException, RecordNotFoundException,
            InsufficientBalanceException, BudgetExceededException;

    void delete(String token, Long transactionId)
            throws RemoteException, UnauthorizedAccessException, RecordNotFoundException,
            InsufficientBalanceException;

    List<String> listTags(String token) throws RemoteException, UnauthorizedAccessException;
}
