package com.staymate.util;

import com.staymate.service.DatabaseCheckService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DBConnectionTest {
    @Test void portDefaultsToMySql() {
        assertEquals(3306, DBConnection.parsePort(null));
        assertEquals(13306, DBConnection.parsePort("13306"));
    }

    @Test void rejectsNonPorts() {
        for (String invalid : new String[]{"0","65536","abc","3306?sslMode=DISABLED"}) {
            assertThrows(IllegalArgumentException.class, () -> DBConnection.parsePort(invalid));
        }
    }

    @Test void noCredentialFallback() {
        assertThrows(IllegalArgumentException.class, () -> new DBConnection("", null));
        assertEquals("Setup needed", new DatabaseCheckService().status(null));
    }
}
