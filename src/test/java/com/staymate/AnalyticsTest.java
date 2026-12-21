package com.staymate;

import com.staymate.dao.*;
import com.staymate.model.User;
import com.staymate.service.ReportPeriod;
import com.staymate.util.Fields;
import com.staymate.util.Report;
import java.math.BigDecimal;
import java.time.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnalyticsTest {
    private ReportPeriod range(String start, String end) {
        return ReportPeriod.read(new Fields(Map.of("from",new String[]{start},"to",new String[]{end})));
    }
    @Test void defaultMonthToDate(){
        var period=ReportPeriod.read(new Fields(Map.of()));
        assertEquals(Fields.today().withDayOfMonth(1), period.start());
        assertEquals(Fields.today(),period.end());
    }
    @Test void leapDayUtcBounds(){
        var period=range("2028-02-29","2028-02-29");
        assertEquals(LocalDateTime.parse("2028-02-28T18:30"),period.utcStart());
        assertEquals(LocalDateTime.parse("2028-02-29T18:30"),period.utcLimit());
    }
    @Test void noPartialDate(){
        assertThrows(IllegalArgumentException.class,()->range("2026-01-03",""));
    }
    @Test void reversedDate(){
        assertThrows(IllegalArgumentException.class,()->range("2026-02-03","2026-01-03"));
    }
    @Test void maximumRange(){
        assertDoesNotThrow(()->range("2025-01-01","2026-12-31"));
        assertThrows(IllegalArgumentException.class,()->range("2025-01-31","2027-01-01"));
    }
    @Test void noInvoices(){
        assertEquals(BigDecimal.ZERO,ReportPeriod.percent(BigDecimal.ZERO,BigDecimal.ZERO));
    }
    @Test void collectionPercentage(){
        assertEquals(new BigDecimal("38.8"), ReportPeriod.percent(new BigDecimal("100"),new BigDecimal("258.06")));
        assertEquals(new BigDecimal("100.0"), ReportPeriod.percent(BigDecimal.TEN,BigDecimal.TEN));
    }
    @Test void occupancyRounding(){
        assertEquals(new BigDecimal("66.7"),ReportPeriod.percent(BigDecimal.valueOf(2),BigDecimal.valueOf(3)));
    }
    @Test void noReportsForOtherRoles(){
        for(String role:new String[]{"MANAGER","RESIDENT","UNKNOWN"}){
            var actor=new User(8,"Test","test@example.invalid","",role);
            assertThrows(SecurityException.class,()->new OwnerReports(null,actor,1,new Fields(Map.of())));
        }
    }
    @Test void csvControls(){
        for(String token:new String[]{"=1","+1","-2","@x"}){
            assertTrue(Report.cell("\t"+token).startsWith("\"'"));
        }
        assertEquals("\"one two\"",Report.cell("one\r\ntwo"));
    }
}
