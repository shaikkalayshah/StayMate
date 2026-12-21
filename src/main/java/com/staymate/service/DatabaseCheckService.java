package com.staymate.service;

import com.staymate.dao.DatabaseCheckDao;
import com.staymate.util.DBConnection;
import java.sql.SQLException;
import java.util.logging.Logger;

public final class DatabaseCheckService {
    private static final Logger LOG = Logger.getLogger(DatabaseCheckService.class.getName());

    public String status(DBConnection db) {
        if (db == null) return "Setup needed";
        try {
            if (new DatabaseCheckDao(db).canReadInventory()) return "Connected";
        } catch (SQLException ex) {
            SQLException cause = ex.getNextException() == null ? ex : ex.getNextException();
            LOG.warning("StayMate database check failed. SQLState=" + cause.getSQLState()
                    + ", error code=" + cause.getErrorCode());
        }
        return "Unavailable";
    }
}
