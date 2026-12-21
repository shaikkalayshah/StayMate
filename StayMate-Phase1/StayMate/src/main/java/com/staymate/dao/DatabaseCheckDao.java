package com.staymate.dao;

import com.staymate.util.DBConnection;
import java.sql.SQLException;

public final class DatabaseCheckDao {
    private final DBConnection db;

    public DatabaseCheckDao(DBConnection db) {
        this.db = db;
    }

    public boolean canReadInventory() throws SQLException {
        // This works even before sample data is loaded. No inventory is sent to the browser.
        try (var connection = db.getConnection();
             var query = connection.prepareStatement("SELECT bed_id FROM staymate_db.beds LIMIT 1")) {
            query.setQueryTimeout(2);
            try (var rows = query.executeQuery()) {
                return rows.getMetaData().getColumnCount() == 1;
            }
        }
    }
}
