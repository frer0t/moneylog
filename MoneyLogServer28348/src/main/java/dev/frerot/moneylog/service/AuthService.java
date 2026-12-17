package dev.frerot.moneylog.service;

import java.rmi.Remote;
import java.rmi.RemoteException;

import dev.frerot.moneylog.dto.SessionDto;
import dev.frerot.moneylog.dto.UserDto;
import dev.frerot.moneylog.exception.DuplicateRecordException;
import dev.frerot.moneylog.exception.InvalidCredentialsException;
import dev.frerot.moneylog.exception.InvalidOtpException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;

public interface AuthService extends Remote {

    UserDto register(String username, String email, String password, String fullName, String phone)
            throws RemoteException, ValidationException, DuplicateRecordException;

    String login(String username, String password)
            throws RemoteException, ValidationException, InvalidCredentialsException;

    SessionDto verifyOtp(String username, String code)
            throws RemoteException, ValidationException, InvalidOtpException;

    void logout(String token) throws RemoteException;

    UserDto me(String token) throws RemoteException, UnauthorizedAccessException;
}
