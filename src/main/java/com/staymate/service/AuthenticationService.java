package com.staymate.service;

import com.staymate.dao.*;
import com.staymate.model.User;
import com.staymate.util.*;
import java.sql.*;
import java.util.*;

public final class AuthenticationService {
    private final DBConnection db;
    private final UserDao users = new UserDao();
    private final ResetDao resets = new ResetDao();

    public AuthenticationService(DBConnection db) { this.db = db; }

    public static String email(String raw) {
        String value = raw.strip().toLowerCase(Locale.ROOT);
        if (value.length()>254 || value.contains("..") || value.startsWith(".") || value.contains(".@") ||
                !value.matches("[a-z0-9._%+'-]{1,64}@[a-z0-9](?:[a-z0-9-]*[a-z0-9])?(?:[.][a-z0-9](?:[a-z0-9-]*[a-z0-9])?)*[.][a-z]{2,63}"))
            throw new IllegalArgumentException("Enter a valid email address.");
        return value;
    }

    public static void validatePassword(String password,String confirm) {
        if (password.length()<8 || password.length()>128 || password.isBlank())
            throw new IllegalArgumentException("Use 8 to 128 characters for your password.");
        if (!password.equals(confirm)) throw new IllegalArgumentException("Passwords do not match.");
    }

    public static User validateUser(String name,String raw,String mobile,String role,boolean accepted) {
        if (!Set.of("OWNER","RESIDENT").contains(role)) throw new IllegalArgumentException("Choose resident or property owner.");
        if (name.isBlank() || name.length()>120 || name.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Enter your full name.");
        String phone = mobile.replace(" ","").replace("-","");
        if (!phone.matches("(?:[+]91)?[6-9][0-9]{9}")) throw new IllegalArgumentException("Enter a 10-digit Indian mobile number.");
        if (!accepted) throw new IllegalArgumentException("Please accept the terms and privacy policy.");
        return new User(0,name.strip(),email(raw),phone,role);
    }

    public void register(User user,String password,String confirm) throws SQLException {
        validatePassword(password,confirm);
        String hash = PasswordUtil.hash(password);
        try (var c = db.getConnection()) {
            users.register(c,user,hash);
        } catch (SQLException ex) {
            if (ex.getErrorCode()==1062) throw new IllegalArgumentException("That email is already registered. Log in or reset your password.");
            throw ex;
        }
    }

    public UserDao.Account login(String raw,String password) throws SQLException {
        if (password.length()>128) return null;
        UserDao.Account account;
        try (var c = db.getConnection()) { account = users.byEmail(c,email(raw),false); }
        return PasswordUtil.matches(password,account==null ? "" : account.hash()) ? account : null;
    }

    // Lock the account first so simultaneous reset requests cannot consume the same code.
    public boolean recovery(String raw,String code,String password,String confirm) throws SQLException {
        String address = email(raw);
        boolean issue = code==null;
        if (!issue) {
            validatePassword(password,confirm);
            if (!code.matches("[A-Za-z0-9_-]{43}")) return false;
        }
        String token = issue ? PasswordUtil.randomToken() : code;
        String hash = issue ? null : PasswordUtil.hash(password);
        try (var c = db.getConnection()) {
            c.setAutoCommit(false);
            try {
                var account = users.byEmail(c,address,true);
                if (account==null || (account.hash().startsWith("!NO_LOGIN!") && !ResetDelivery.mode().equals("local"))) {
                    c.rollback();
                    return false;
                }
                long id = account.user().id();
                if (issue) resets.create(c,id,PasswordUtil.digest(token));
                else if (!resets.consume(c,id,PasswordUtil.digest(token),hash)) {
                    c.rollback();
                    return false;
                }
                c.commit();
                address = account.user().email();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
        }
        if (issue) ResetDelivery.send(address,token);
        return true;
    }
}
