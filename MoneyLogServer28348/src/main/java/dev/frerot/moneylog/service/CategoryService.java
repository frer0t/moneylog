package dev.frerot.moneylog.service;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.enums.CategoryType;
import dev.frerot.moneylog.exception.DuplicateRecordException;
import dev.frerot.moneylog.exception.RecordNotFoundException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;

public interface CategoryService extends Remote {

    List<CategoryDto> list(String token) throws RemoteException, UnauthorizedAccessException;

    List<CategoryDto> listByType(String token, CategoryType type)
            throws RemoteException, UnauthorizedAccessException, ValidationException;

    CategoryDto create(String token, CategoryDto category)
            throws RemoteException, UnauthorizedAccessException, ValidationException, DuplicateRecordException;

    CategoryDto update(String token, CategoryDto category)
            throws RemoteException, UnauthorizedAccessException, ValidationException, DuplicateRecordException,
            RecordNotFoundException;

    void delete(String token, Long categoryId)
            throws RemoteException, UnauthorizedAccessException, RecordNotFoundException, ValidationException;
}
