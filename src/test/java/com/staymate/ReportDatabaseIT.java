package com.staymate;

import com.staymate.dao.*;
import com.staymate.model.User;
import com.staymate.service.ReportPeriod;
import com.staymate.util.*;
import java.io.*;
import java.sql.*;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/** Run explicitly against an isolated demo DB with -Dtest=ReportDatabaseIT test. No writes. */
class ReportDatabaseIT {
    private static DBConnection pool;
    private Connection connection;
    private StayDao db;
    private final User owner=new User(1,"Demo owner","meera1@example.invalid","","OWNER");
    @BeforeAll static void setup(){
        pool=new DBConnection(System.getenv("STAYMATE_TEST_DB_PASSWORD"),System.getenv("STAYMATE_TEST_DB_PORT"));
    }
    @BeforeEach void open()throws SQLException{
        connection=pool.getConnection();
        connection.setReadOnly(true);
        connection.setAutoCommit(false);
        db=new StayDao(connection);
        assertNotNull(db.first("SELECT user_id FROM users WHERE user_id=1 AND email='meera1@example.invalid'"));
    }
    @AfterEach void close()throws SQLException {
        if(connection!=null)try{connection.rollback();}finally{connection.close();}
    }
    @AfterAll static void shutdown(){if(pool!=null)pool.close();}
    private Fields query(String report) {
        return new Fields(Map.of("report",new String[]{report}));
    }
    @Test void rejectUnownedProperty(){
        assertThrows(SecurityException.class,()->new OwnerReports(db,owner,3,query("rent")));
    }
    @Test void rejectUnassignedManager(){
        var manager=new User(3,"Demo manager","kavita3@example.invalid","","MANAGER");
        assertThrows(SecurityException.class,()->new AnalyticsDao(db,manager,3));
    }
    @Test void reportViewsAndExports() throws SQLException{
        for(String kind:List.of("occupancy","rent","expenses","cash","residents","complaints")){
            Fields f=query(kind);
            var reports=new OwnerReports(db,owner,1,f);
            Map<String,Object> m=new HashMap<>();
            reports.load(m,f);
            assertFalse(((Map<?,?>)m.get("totals")).isEmpty());
            assertTrue(((List<?>)m.get("reportRows")).size()<=OwnerReports.PAGE_SIZE);
            var buffer=new StringWriter();
            reports.export(new PrintWriter(buffer),"Amber Courtyard (Demo)");
            assertTrue(buffer.toString().startsWith("\ufeffProperty,Period,"));
            assertFalse(buffer.toString().contains("Orchard Lofts (Demo)"));
        }
    }
    @Test void monthlySumsMatchCash()throws SQLException{
        var analytics=new AnalyticsDao(db,owner,1);
        var period=new ReportPeriod(Fields.today().minusMonths(5).withDayOfMonth(1),Fields.today());
        var months=analytics.months(period);
        var total=analytics.cash(period);
        assertEquals(6,months.size());
        for(String field:List.of("net","income","spending")){
            var sum=months.stream().map(r->r.money(field)).reduce(java.math.BigDecimal.ZERO,java.math.BigDecimal::add);
            assertEquals(0,total.money(field).compareTo(sum));
        }
    }
    @Test void verifiedOnly()throws SQLException{
        var period=ReportPeriod.read(query("cash"));
        var cash=new AnalyticsDao(db,owner,1).cash(period);
        var actual=db.require("""
            SELECT COALESCE(SUM(amount),0.00) expected FROM payments
            WHERE verification_status='VERIFIED' AND payment_date BETWEEN ? AND ?
            AND invoice_id IN (SELECT invoice_id FROM invoices WHERE property_id=1)
            """,period.start(),period.end());
        assertEquals(0,cash.money("income").compareTo(actual.money("expected")));
    }
    @Test void emptyRange()throws SQLException{
        var before=java.time.LocalDate.of(1900,1,1);
        var analytics=new AnalyticsDao(db,owner,1);
        assertEquals(0,analytics.cash(new ReportPeriod(before,before)).money("net").signum());
    }
}
