package dev.frerot.moneylog.service.impl;

import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

import dev.frerot.moneylog.dao.UserDao;
import dev.frerot.moneylog.dto.UserDto;
import dev.frerot.moneylog.enums.Role;
import dev.frerot.moneylog.exception.RecordNotFoundException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.model.User;
import dev.frerot.moneylog.model.UserProfile;
import dev.frerot.moneylog.service.UserService;
import dev.frerot.moneylog.util.DtoMapper;
import dev.frerot.moneylog.util.SessionManager;
import dev.frerot.moneylog.util.Validator;

public class UserServiceImpl extends UnicastRemoteObject implements UserService {

    private static final long serialVersionUID = 1L;

    private final transient UserDao userDao = new UserDao();

    public UserServiceImpl(int port) throws RemoteException {
        super(port);
    }

    @Override
    public UserDto updateMyProfile(String token, String fullName, String phone, String currency,
            BigDecimal monthlyIncome) throws UnauthorizedAccessException, ValidationException {
        SessionManager.UserSession session = SessionManager.require(token);
        String cleanName = Validator.maxLength(Validator.required(fullName, "Full name"), 100, "Full name");
        String cleanPhone = Validator.phone(phone);
        String cleanCurrency = Validator.currency(currency);
        BigDecimal income = monthlyIncome == null ? null : Validator.nonNegativeAmount(monthlyIncome, "Monthly income");

        User user = userDao.findById(session.userId())
                .orElseThrow(() -> new UnauthorizedAccessException("Your account no longer exists."));
        UserProfile profile = user.getProfile();
        if (profile == null) {
            profile = new UserProfile();
            user.setProfile(profile);
        }
        profile.setFullName(cleanName);
        profile.setPhone(cleanPhone);
        profile.setCurrency(cleanCurrency);
        profile.setMonthlyIncome(income);
        return DtoMapper.toDto(userDao.update(user));
    }

    @Override
    public List<UserDto> listUsers(String token) throws UnauthorizedAccessException {
        SessionManager.requireAdmin(token);
        return userDao.findAll().stream().map(DtoMapper::toDto).toList();
    }

    @Override
    public UserDto setActive(String token, Long userId, boolean active)
            throws UnauthorizedAccessException, RecordNotFoundException, ValidationException {
        SessionManager.UserSession admin = SessionManager.requireAdmin(token);
        Validator.required(userId, "User");
        if (userId.equals(admin.userId())) {
            throw new ValidationException("You can't deactivate your own account");
        }
        User user = findUser(userId);
        user.setActive(active);
        User saved = userDao.update(user);
        if (!active) {
            SessionManager.removeUser(userId);
        }
        return DtoMapper.toDto(saved);
    }

    @Override
    public UserDto changeRole(String token, Long userId, Role role)
            throws UnauthorizedAccessException, RecordNotFoundException, ValidationException {
        SessionManager.UserSession admin = SessionManager.requireAdmin(token);
        Validator.required(userId, "User");
        Validator.required(role, "Role");
        if (userId.equals(admin.userId())) {
            throw new ValidationException("You can't change your own role");
        }
        User user = findUser(userId);
        user.setRole(role);
        User saved = userDao.update(user);
        SessionManager.removeUser(userId);
        return DtoMapper.toDto(saved);
    }

    private User findUser(Long userId) throws RecordNotFoundException {
        return userDao.findById(userId).orElseThrow(() -> new RecordNotFoundException("User not found"));
    }
}
