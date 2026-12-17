package dev.frerot.moneylog.service;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import dev.frerot.moneylog.dto.BudgetDto;
import dev.frerot.moneylog.exception.DuplicateRecordException;
import dev.frerot.moneylog.exception.RecordNotFoundException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;

public interface BudgetService extends Remote {

    List<BudgetDto> list(String token) throws RemoteException, UnauthorizedAccessException;

    BudgetDto create(String token, BudgetDto budget)
            throws RemoteException, UnauthorizedAccessException, ValidationException, DuplicateRecordException,
            RecordNotFoundException;

    BudgetDto update(String token, BudgetDto budget)
            throws RemoteException, UnauthorizedAccessException, ValidationException, DuplicateRecordException,
            RecordNotFoundException;

    void delete(String token, Long budgetId)
            throws RemoteException, UnauthorizedAccessException, RecordNotFoundException;
}
