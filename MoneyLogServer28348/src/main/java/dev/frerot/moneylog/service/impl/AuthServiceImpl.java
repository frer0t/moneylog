package dev.frerot.moneylog.service.impl;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.frerot.moneylog.dao.OtpDao;
import dev.frerot.moneylog.dao.UserDao;
import dev.frerot.moneylog.dto.SessionDto;
import dev.frerot.moneylog.dto.UserDto;
import dev.frerot.moneylog.enums.Role;
import dev.frerot.moneylog.exception.DuplicateRecordException;
import dev.frerot.moneylog.exception.InvalidCredentialsException;
import dev.frerot.moneylog.exception.InvalidOtpException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.messaging.NotificationEvent;
import dev.frerot.moneylog.messaging.NotificationProducer;
import dev.frerot.moneylog.model.OtpCode;
import dev.frerot.moneylog.model.User;
import dev.frerot.moneylog.model.UserProfile;
import dev.frerot.moneylog.service.AuthService;
import dev.frerot.moneylog.util.DtoMapper;
import dev.frerot.moneylog.util.PasswordUtil;
import dev.frerot.moneylog.util.SessionManager;
import dev.frerot.moneylog.util.Validator;

public class AuthServiceImpl extends UnicastRemoteObject implements AuthService {

    private static final long serialVersionUID = 1L;
    private static final Logger OTP_LOG = LoggerFactory.getLogger("OTP");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int OTP_MINUTES = 5;
    private static final int MAX_OTP_ATTEMPTS = 5;

    private final transient UserDao userDao = new UserDao();
    private final transient OtpDao otpDao = new OtpDao();
    private final transient Map<Long, Integer> failedOtpAttempts = new ConcurrentHashMap<>();

    public AuthServiceImpl(int port) throws RemoteException {
        super(port);
    }

    @Override
    public UserDto register(String username, String email, String password, String fullName, String phone)
            throws ValidationException, DuplicateRecordException {
        String cleanUsername = Validator.username(username);
        String cleanEmail = Validator.email(email);
        Validator.password(password);
        String cleanName = Validator.maxLength(Validator.required(fullName, "Full name"), 100, "Full name");
        String cleanPhone = Validator.phone(phone);

        if (userDao.existsByUsername(cleanUsername)) {
            throw new DuplicateRecordException("Username '" + cleanUsername + "' is already taken");
        }
        if (userDao.existsByEmail(cleanEmail)) {
            throw new DuplicateRecordException("Email '" + cleanEmail + "' is already registered");
        }

        User user = new User(cleanUsername, cleanEmail, PasswordUtil.hash(password), Role.user);
        user.setProfile(new UserProfile(cleanName, cleanPhone, "RWF", null));
        try {
            userDao.save(user);
        } catch (ConstraintViolationException e) {
            throw new DuplicateRecordException("Username or email is already registered");
        }
        return DtoMapper.toDto(user);
    }

    @Override
    public String login(String username, String password) throws ValidationException, InvalidCredentialsException {
        String cleanUsername = Validator.required(username, "Username");
        Validator.required(password, "Password");

        User user = userDao.findByUsername(cleanUsername).orElse(null);
        if (user == null || !PasswordUtil.verify(password, user.getPassword())) {
            throw new InvalidCredentialsException("Wrong username or password");
        }
        if (!user.isActive()) {
            throw new InvalidCredentialsException("This account is deactivated. Contact an administrator.");
        }

        issueOtp(user);
        return maskEmail(user.getEmail());
    }

    @Override
    public SessionDto verifyOtp(String username, String code) throws ValidationException, InvalidOtpException {
        String cleanCode = Validator.otp(code);
        User user = userDao.findByUsername(Validator.required(username, "Username"))
                .orElseThrow(() -> new InvalidOtpException("Invalid code. Please log in again."));

        OtpCode otp = otpDao.findLatestUnused(user.getId())
                .orElseThrow(() -> new InvalidOtpException("No active code. Please log in again to get a new one."));

        if (otp.isExpired()) {
            otpDao.markUsed(otp.getId());
            failedOtpAttempts.remove(user.getId());
            throw new InvalidOtpException("This code has expired. Please log in again to get a new one.");
        }

        if (!PasswordUtil.verify(cleanCode, otp.getCode())) {
            int attempts = failedOtpAttempts.merge(user.getId(), 1, Integer::sum);
            if (attempts >= MAX_OTP_ATTEMPTS) {
                otpDao.markUsed(otp.getId());
                failedOtpAttempts.remove(user.getId());
                throw new InvalidOtpException("Too many wrong codes. Please log in again to get a new one.");
            }
            throw new InvalidOtpException("Wrong code. " + (MAX_OTP_ATTEMPTS - attempts) + " attempts left.");
        }

        otpDao.markUsed(otp.getId());
        failedOtpAttempts.remove(user.getId());
        String token = SessionManager.create(user);
        String fullName = user.getProfile() == null ? user.getUsername() : user.getProfile().getFullName();
        return new SessionDto(token, user.getId(), user.getUsername(), fullName, user.getRole());
    }

    @Override
    public void logout(String token) {
        SessionManager.remove(token);
    }

    @Override
    public UserDto me(String token) throws UnauthorizedAccessException {
        SessionManager.UserSession session = SessionManager.require(token);
        return userDao.findById(session.userId())
                .map(DtoMapper::toDto)
                .orElseThrow(() -> new UnauthorizedAccessException("Your account no longer exists."));
    }

    private void issueOtp(User user) {
        otpDao.markAllUsed(user.getId());
        failedOtpAttempts.remove(user.getId());
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(OTP_MINUTES);
        otpDao.save(new OtpCode(user, PasswordUtil.hash(code), expiresAt));
        OTP_LOG.info("user={} email={} code={} otp issued, expires={}", user.getUsername(), user.getEmail(), code,
                expiresAt.withNano(0));
        String fullName = user.getProfile() == null ? null : user.getProfile().getFullName();
        NotificationProducer.publish(NotificationEvent.otp(user.getEmail(), user.getUsername(), fullName, code,
                expiresAt.withNano(0).toString()));
    }

    private static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return email;
        }
        return email.charAt(0) + "*".repeat(at - 1) + email.substring(at);
    }
}
