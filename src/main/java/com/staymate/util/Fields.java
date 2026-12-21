package com.staymate.util;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public record Fields(Map<String,String[]> values) {
    public static void check(boolean good,String message) {
        if(!good) throw new IllegalArgumentException(message);
    }
    public static LocalDate today() { return LocalDate.now(ZoneId.of("Asia/Kolkata")); }
    public String get(String key) {
        var value=values.get(key);
        return value==null?"":value[0].strip();
    }
    public boolean yes(String key) { return "1".equals(get(key)); }
    public String text(String key,int length,boolean required) {
        String value=get(key);
        check(!required || !value.isBlank(),"Enter "+key.replace('_',' ')+".");
        check(value.length()<=length,"Shorten "+key.replace('_',' ')+".");
        return value.isEmpty()?null:value;
    }
    public long id(String key) {
        check(get(key).matches("[1-9][0-9]{0,17}"),"Select a valid "+key+".");
        return Long.parseLong(get(key));
    }
    public int number(String key,int min,int max) {
        check(get(key).matches("[0-9]{1,8}"),"Enter a whole number for "+key+".");
        int n=Integer.parseInt(get(key));
        check(n>=min && n<=max,key+" must be between "+min+" and "+max+".");
        return n;
    }
    public BigDecimal amount(String key) {
        check(get(key).matches("[0-9]{1,10}([.][0-9]{1,2})?"),"Enter a non-negative amount for "+key+".");
        return new BigDecimal(get(key));
    }
    public LocalDate date(String key) {
        try {
            LocalDate d=LocalDate.parse(get(key));
            check(d.getYear()>=1900 && d.getYear()<=2200,"Invalid year.");
            return d;
        } catch(DateTimeException e) { throw new IllegalArgumentException("Enter a valid date."); }
    }
    public String one(String key,String... options) {
        check(Arrays.asList(options).contains(get(key)),"Choose a valid "+key+".");
        return get(key);
    }
    public String phone(String key) {
        String value=get(key).replace(" ","").replace("-","");
        check(value.matches("[+]?[0-9]{10,15}"),"Enter a valid phone number.");
        return value;
    }
}
