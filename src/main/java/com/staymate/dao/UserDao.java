package com.staymate.dao;

import com.staymate.model.User;
import com.staymate.util.PasswordUtil;
import java.sql.*;
import java.util.*;

public final class UserDao {
    private static final String SELECT = """
        SELECT user_id,full_name,email,phone,role,password_hash
        FROM users WHERE account_status='ACTIVE' AND
        """;
    public record Account(User user, String hash) {
        public byte[] stamp() { return PasswordUtil.digest(hash); }
        @Override public String toString() { return "Account " + user.id(); }
    }

    private Account find(Connection c, String where, Object key) throws SQLException {
        try (var s = c.prepareStatement(SELECT + where)) {
            s.setObject(1, key);
            try (var r = s.executeQuery()) {
                if (!r.next()) return null;
                return new Account(new User(r.getLong(1), r.getString(2), r.getString(3),
                        r.getString(4), r.getString(5)), r.getString(6));
            }
        }
    }
    public Account active(Connection c, long id) throws SQLException {
        return find(c, "user_id=?", id);
    }
    public Account byEmail(Connection c, String email, boolean lock) throws SQLException {
        return find(c, lock ? "email=? FOR UPDATE" : "email=?", email);
    }
    public void register(Connection c, User user, String hash) throws SQLException {
        try (var s = c.prepareStatement("INSERT INTO users(full_name,email,phone,role,password_hash) VALUES(?,?,?,?,?)")) {
            s.setString(1,user.name());
            s.setString(2,user.email());
            s.setString(3,user.phone());
            s.setString(4,user.role());
            s.setString(5,hash);
            s.executeUpdate();
        }
    }

    public List<Map<String,Object>> properties(Connection c, User user, long requested) throws SQLException {
        String scope = switch (user.role()) {
            case "OWNER" -> "p.owner_id=?";
            case "MANAGER" -> """
                EXISTS (SELECT 1 FROM property_managers m WHERE m.property_id=p.property_id
                    AND m.manager_id=? AND m.active=1)
                """;
            case "RESIDENT" -> """
                EXISTS (SELECT 1 FROM allocations a WHERE a.property_id=p.property_id
                    AND a.resident_id=? AND a.allocation_status IN ('ACTIVE','NOTICE_PERIOD'))
                """;
            default -> throw new SQLException("Invalid role");
        };
        String sql = "SELECT p.property_id,p.property_name,p.city FROM properties p " +
                "WHERE p.property_status='ACTIVE' AND " + scope +
                " AND (?=0 OR p.property_id=?) ORDER BY p.property_name LIMIT 20";
        try (var s = c.prepareStatement(sql)) {
            s.setLong(1,user.id());
            s.setLong(2,requested);
            s.setLong(3,requested);
            List<Map<String,Object>> rows = new ArrayList<>();
            try (var r = s.executeQuery()) {
                while (r.next()) rows.add(Map.of("id",r.getLong(1),"name",r.getString(2),"city",r.getString(3)));
            }
            return rows;
        }
    }
}
