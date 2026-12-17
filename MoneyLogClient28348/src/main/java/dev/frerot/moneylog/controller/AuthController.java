package dev.frerot.moneylog.controller;

import dev.frerot.moneylog.dto.SessionDto;
import dev.frerot.moneylog.dto.UserDto;
import dev.frerot.moneylog.util.ServerConnection;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.UiValidator;

public class AuthController {

    public String login(String username, char[] password) throws Exception {
        String name = UiValidator.required(username, "Username");
        if (password == null || password.length == 0) {
            UiValidator.required("", "Password");
        }
        return ServerConnection.auth().login(name, new String(password));
    }

    public SessionDto verifyOtp(String username, String code) throws Exception {
        SessionDto session = ServerConnection.auth().verifyOtp(username, UiValidator.otp(code));
        Session.start(session);
        return session;
    }

    public UserDto register(String fullName, String username, String email, String phone, char[] password,
            char[] confirm) throws Exception {
        String name = UiValidator.text(fullName, 100, "Full name");
        String user = UiValidator.username(username);
        String mail = UiValidator.email(email);
        String tel = UiValidator.phone(phone);
        String pass = UiValidator.password(password);
        UiValidator.passwordsMatch(password, confirm);
        return ServerConnection.auth().register(user, mail, pass, name, tel);
    }

    public void logout() {
        String token = Session.token();
        Session.clear();
        if (token != null) {
            try {
                ServerConnection.auth().logout(token);
            } catch (Exception ignored) {
            }
        }
    }
}
