package com.staymate.dao;

import java.sql.*;

public final class ResetDao {
    public void expireAll(Connection c, long id) throws SQLException {
        try (var s = c.prepareStatement("""
                UPDATE password_reset_tokens SET used_at=NOW()
                WHERE user_id=? AND used_at IS NULL AND expires_at>NOW()
                """)) {
            s.setLong(1,id);
            s.executeUpdate();
        }
    }

    public void create(Connection c,long id,byte[] digest) throws SQLException {
        expireAll(c,id);
        try (var s = c.prepareStatement("""
                INSERT INTO password_reset_tokens(user_id,token_hash,expires_at)
                VALUES (?,?,NOW()+INTERVAL 15 MINUTE)
                """)) {
            s.setLong(1,id);
            s.setBytes(2,digest);
            s.executeUpdate();
        }
    }

    public boolean consume(Connection c,long id,byte[] digest,String hash) throws SQLException {
        try (var s = c.prepareStatement("""
                UPDATE password_reset_tokens SET used_at=NOW()
                WHERE user_id=? AND token_hash=? AND used_at IS NULL AND expires_at>NOW()
                """)) {
            s.setLong(1,id);
            s.setBytes(2,digest);
            if (s.executeUpdate()!=1) return false;
        }
        try (var s = c.prepareStatement("UPDATE users SET password_hash=? WHERE user_id=? AND account_status='ACTIVE'")) {
            s.setString(1,hash);
            s.setLong(2,id);
            if (s.executeUpdate()!=1) throw new SQLException("Account changed");
        }
        expireAll(c,id);
        return true;
    }
}
