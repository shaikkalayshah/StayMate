package com.staymate.service;

import com.staymate.dao.StayDao;
import com.staymate.dao.StayDao.Row;
import com.staymate.model.User;
import com.staymate.util.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import static com.staymate.util.Fields.*;

/** One action, one JDBC transaction. Never trust a form's property or resident identity. */
public final class Operations {
    public static final Set<String> TABS=Set.of("rent","payments","deposits","expenses","complaints","menu","absences","visits","notices","inbox","account","policy");
    final StayDao d;
    final Fields f;
    final User user;
    final boolean resident,owner;
    final long uid;
    long p;
    Row active;
    final byte[] upload;
    final String op;
    String result="Changes saved.";
    long target;

    public Operations(StayDao d,User user,Fields f,byte[] upload) {
        this.d=d;this.user=user;this.f=f;this.upload=upload;op=f.get("op");
        uid=user.id();owner=user.role().equals("OWNER");resident=user.role().equals("RESIDENT");
    }
    static void permit(boolean permitted) { if(!permitted)throw new SecurityException(); }
    static void changed(int n) {check(n==1,"The record changed or is unavailable. Refresh and try again.");}
    Row current() {
        check(active!=null,"An active stay is required.");
        return active;
    }
    long id() {return target=f.id("id");}
    String file() throws SQLException {
        if(upload==null)return null;
        String key=UUID.randomUUID().toString();
        d.change("INSERT INTO service_files VALUES(?,?)",key,upload);
        return key;
    }
    BigDecimal positive() {
        var amount=f.amount("amount");check(amount.signum()>0,"Enter a positive amount.");return amount;
    }
    LocalDate past(String key) {
        var date=f.date(key);check(!date.isAfter(today()),"Choose today or an earlier date.");return date;
    }
    LocalTime time(String key) {
        try{return LocalTime.parse(f.get(key));}catch(DateTimeException ex){throw new IllegalArgumentException("Check the time.");}
    }
    public StayService.Result execute() throws SQLException {
        if(!resident){
            p=f.id("propertyId");
            var property=d.require("SELECT owner_id FROM properties WHERE property_id=? AND property_status='ACTIVE' FOR UPDATE",p);
            permit(owner ? property.id("owner_id")==uid : user.role().equals("MANAGER") &&
                  d.first("SELECT manager_id FROM property_managers WHERE property_id=? AND manager_id=? AND active=1 FOR UPDATE",p,uid)!=null);
        } else {
            active=d.first("SELECT * FROM allocations WHERE active_resident=? FOR UPDATE",uid);
            if(active!=null)p=active.id("property_id");
        }
        String key=f.get("submission");
        check(key.matches("[0-9a-f-]{36}"),"Reload the form before submitting.");
        d.change("INSERT INTO operation_keys(user_id,submission,operation) VALUES(?,?,?)",uid,key,f.text("op",36,true));
        String tab=switch(op) {
            case "generate","adjust","pay","verify","rejectPayment","reverse","deposit","refund","expense","policy","cancelBill" -> new BillingService(this).run();
            case "complain","updateTicket","reply","rate","reopen","saveMeal","publishWeek","feedback","absence","decideLeave","visit","visitorState","announce","archiveNotice" -> new CommunityService(this).run();
            case "mark","preferences","contact","changePassword" -> personal();
            default -> throw new SecurityException();
        };
        d.change("INSERT INTO audit_logs(user_id,property_id,action_type,entity_type,entity_id,safe_change_summary) VALUES(?,?,?,?,?,?)",
                uid,p==0?null:p,op,tab,target==0?null:target,"StayMate operation completed");
        return new StayService.Result(resident?0:p,tab,result);
    }
    private String personal() throws SQLException {
        permit(resident);
        switch(op) {
            case "mark" -> {
                long id=f.get("id").isEmpty()?0:id();
                d.change("UPDATE notifications SET is_read=1,read_at=NOW() WHERE user_id=? AND is_read=0 AND (?=0 OR notification_id=?)",uid,id,id);
                return "inbox";
            }
            case "preferences" -> d.change("""
                INSERT INTO resident_preferences VALUES(?,?,?) AS newval ON DUPLICATE KEY UPDATE
                meal_alerts=newval.meal_alerts,bulletin_alerts=newval.bulletin_alerts
                """,uid,f.yes("meal"),f.yes("bulletin"));
            case "contact" -> {
                var updated=AuthenticationService.validateUser(f.get("name"),user.email(),f.get("phone"),"RESIDENT",true);
                d.change("UPDATE users SET full_name=?,phone=? WHERE user_id=?",updated.name(),updated.phone(),uid);
            }
            case "changePassword" -> {
                var old=d.require("SELECT password_hash FROM users WHERE user_id=? FOR UPDATE",uid);
                String password=raw("password");
                check(PasswordUtil.matches(raw("currentPassword"),old.str("password_hash")),"Current password is incorrect.");
                AuthenticationService.validatePassword(password,raw("confirm"));
                check(!password.equals(raw("currentPassword")),"Choose a new password.");
                d.change("UPDATE users SET password_hash=? WHERE user_id=?",PasswordUtil.hash(password),uid);
                d.change("UPDATE password_reset_tokens SET used_at=NOW() WHERE user_id=? AND used_at IS NULL AND expires_at>NOW()",uid);
            }
        }
        return "account";
    }
    private String raw(String key) {return f.values().getOrDefault(key,new String[]{""})[0];}
}
