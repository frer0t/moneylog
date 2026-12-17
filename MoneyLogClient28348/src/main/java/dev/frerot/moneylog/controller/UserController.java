package dev.frerot.moneylog.controller;

import java.math.BigDecimal;
import java.util.List;

import dev.frerot.moneylog.dto.UserDto;
import dev.frerot.moneylog.enums.Role;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.util.ServerConnection;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.UiValidator;

public class UserController {

    public record ProfileForm(String fullName, String phone, String currency, BigDecimal monthlyIncome) {
    }

    public UserDto me() throws Exception {
        return ServerConnection.auth().me(Session.token());
    }

    public ProfileForm profile(String fullName, String phone, String currency, String monthlyIncome)
            throws ValidationException {
        return new ProfileForm(
                UiValidator.text(fullName, 100, "Full name"),
                UiValidator.phone(phone),
                UiValidator.currency(currency),
                UiValidator.optionalAmount(monthlyIncome, "Monthly income"));
    }

    public UserDto saveProfile(ProfileForm form) throws Exception {
        UserDto user = ServerConnection.users().updateMyProfile(Session.token(), form.fullName(), form.phone(),
                form.currency(), form.monthlyIncome());
        Session.setFullName(user.fullName());
        Session.setCurrency(user.currency());
        return user;
    }

    public List<UserDto> list() throws Exception {
        return ServerConnection.users().listUsers(Session.token());
    }

    public UserDto apply(UserDto user, Role role, boolean active) throws Exception {
        UserDto result = user;
        if (role != user.role()) {
            result = ServerConnection.users().changeRole(Session.token(), user.id(), role);
        }
        if (active != user.active()) {
            result = ServerConnection.users().setActive(Session.token(), user.id(), active);
        }
        return result;
    }
}
