package dev.frerot.moneylog.service;

import java.math.BigDecimal;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import dev.frerot.moneylog.dto.UserDto;
import dev.frerot.moneylog.enums.Role;
import dev.frerot.moneylog.exception.RecordNotFoundException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;

public interface UserService extends Remote {

    UserDto updateMyProfile(String token, String fullName, String phone, String currency, BigDecimal monthlyIncome)
            throws RemoteException, UnauthorizedAccessException, ValidationException;

    List<UserDto> listUsers(String token) throws RemoteException, UnauthorizedAccessException;

    UserDto setActive(String token, Long userId, boolean active)
            throws RemoteException, UnauthorizedAccessException, RecordNotFoundException, ValidationException;

    UserDto changeRole(String token, Long userId, Role role)
            throws RemoteException, UnauthorizedAccessException, RecordNotFoundException, ValidationException;
}
