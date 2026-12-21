package com.staymate;

import com.staymate.service.*;
import com.staymate.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class OperationsTest {
    private final BigDecimal rent=new BigDecimal("258.06");
    private String status(String paid,boolean late) {
        return BillingService.status(rent,new BigDecimal(paid),late);
    }
    @Test void noPayment(){assertEquals("UNPAID",status("0",false));}
    @Test void partialPayment(){assertEquals("PARTIALLY_PAID",status("258.05",false));}
    @Test void withinGrace(){assertEquals("PAID",status("258.06",false));}
    @Test void fullLatePayment(){assertEquals("PAID",status("258.06",true));}
    @Test void lateBalance(){assertEquals("OVERDUE",status("120",true));}
    @Test void noOverpayment(){assertThrows(IllegalArgumentException.class,()->status("258.07",false));}
    @Test void noNegativeBalanceOfPayments(){assertThrows(IllegalArgumentException.class,()->status("-1",false));}
    @Test void sameDayCheckout(){
        assertEquals(rent,AccommodationService.prorate(new BigDecimal("8000"),1,31));
    }
    @Test void invalidMonth(){assertThrows(IllegalArgumentException.class,()->BillingService.month("2026-13"));}
    @Test void leapYear(){assertEquals(29,BillingService.month("2028-02").lengthOfMonth());}
    @Test void menuSunday(){
        assertEquals(LocalDate.of(2026,12,28),CommunityService.monday(LocalDate.of(2027,1,3)));
    }
    @Test void sameDayLeave(){
        LocalDate day=Fields.today().plusDays(1);
        assertDoesNotThrow(()->CommunityService.dates(day,day,day));
    }
    @Test void returnBeforeEnd(){
        LocalDate day=Fields.today().plusDays(1);
        assertThrows(IllegalArgumentException.class,()->CommunityService.dates(day,day.plusDays(1),day));
    }
    @Test void csvFormula(){assertEquals("\"'=1+1\"",Report.cell("=1+1"));}
    @Test void csvQuote(){assertEquals("\"A\"\"B\"",Report.cell("A\"B"));}
    @Test void cancelledInvoiceHasNoCollectibleBalance(){
        var row=new com.staymate.dao.StayDao.Row();
        row.put("invoice_status","CANCELLED");
        row.put("outstanding_amount",rent);
        var csv=new java.io.StringWriter();
        Report.write(new java.io.PrintWriter(csv),"rent",java.util.List.of(row));
        assertTrue(csv.toString().contains("\"0.00\",\"CANCELLED\""));
        assertEquals(rent,row.get("outstanding_amount"));
    }
}
