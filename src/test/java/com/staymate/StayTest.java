package com.staymate;

import static org.junit.jupiter.api.Assertions.*;
import com.staymate.util.Fields;
import static com.staymate.service.AccommodationService.prorate;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Map;

class StayTest {
    private Fields field(String value) {return new Fields(Map.of("v",new String[]{value}));}
    private final BigDecimal rent=new BigDecimal("9000");
    @Test void leapFebruary() {assertEquals(new BigDecimal("310.34"),prorate(rent,1,29));}
    @Test void wholeMonth() {assertEquals(new BigDecimal("9000.00"),prorate(rent,31,31));}
    @Test void halfPaise() {assertEquals(new BigDecimal("0.01"),prorate(new BigDecimal("0.01"),15,30));}
    @Test void invalidPeriod() {
        assertThrows(IllegalArgumentException.class,()->prorate(rent,31,30));
        assertThrows(IllegalArgumentException.class,()->prorate(rent,0,0));
    }
    @Test void money() {
        for(String v:new String[]{"-1","1e8","0.001","99999999999"})
            assertThrows(IllegalArgumentException.class,()->field(v).amount("v"));
    }
    @Test void capacity() {
        assertEquals(6,field("6").number("v",1,6));
        assertThrows(IllegalArgumentException.class,()->field("7").number("v",1,6));
    }
    @Test void ids() {assertThrows(IllegalArgumentException.class,()->field("0").id("v"));}
    @Test void dates() {assertThrows(IllegalArgumentException.class,()->field("2026-02-29").date("v"));}
}
