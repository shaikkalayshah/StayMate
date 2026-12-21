package com.staymate.service;

import com.staymate.dao.StayDao;
import com.staymate.dao.StayDao.Row;
import com.staymate.util.Fields;
import java.sql.SQLException;
import java.time.*;
import static com.staymate.util.Fields.*;
import static com.staymate.service.Operations.*;

public final class CommunityService {
    private final Operations x;
    private final StayDao d;
    private final Fields f;
    private final long uid,p;
    private final boolean resident;
    public static final String CATEGORIES="WI_FI,ELECTRICITY,PLUMBING,WATER_SUPPLY,CLEANING,FOOD_QUALITY,FURNITURE,AC_OR_FAN,SECURITY,OTHER";
    public static final String TOPICS="GENERAL,RENT_REMINDER,FOOD_MENU_UPDATE,MAINTENANCE,UTILITY_INTERRUPTION,HOLIDAY,PROPERTY_RULES,EMERGENCY_INFORMATION";
    public static final String MEALS="BREAKFAST,LUNCH,EVENING_SNACKS,DINNER";
    CommunityService(Operations x){this.x=x;d=x.d;f=x.f;uid=x.uid;p=x.p;resident=x.resident;}
    private String priority(){return f.one("priority","LOW","MEDIUM","HIGH","URGENT");}
    private long stay(){permit(resident);return x.current().id("allocation_id");}
    String run() throws SQLException {
        return switch(x.op){
            case "complain","updateTicket","reply","rate","reopen" -> {ticket();yield "complaints";}
            case "saveMeal","publishWeek","feedback" -> {menu();yield "menu";}
            case "absence","decideLeave" -> {absence();yield "absences";}
            case "visit","visitorState" -> {visitor();yield "visits";}
            default -> {notice();yield "notices";}
        };
    }
    private void ticket() throws SQLException {
        if(x.op.equals("complain")){
            long id=d.add("""
                INSERT INTO complaints(resident_id,property_id,allocation_id,title,category,description,priority,attachment_path)
                VALUES(?,?,?,?,?,?,?,?)
                """,uid,p,stay(),f.text("title",150,true),f.one("category",CATEGORIES.split(",")),f.text("description",2000,true),priority(),x.file());
            x.target=id;
            d.change("INSERT INTO complaint_updates(complaint_id,updated_by,new_status,comment) VALUES(?,?,'OPEN','Request submitted')",id,uid);
            return;
        }
        long id=x.id();
        var t=d.require("SELECT *,resolved_at>=NOW()-INTERVAL 7 DAY eligible FROM complaints WHERE complaint_id=? AND property_id=? FOR UPDATE",id,p);
        if(resident)permit(t.id("resident_id")==uid && x.active!=null);
        String old=t.str("complaint_status"),next=old;
        check(!old.equals("CLOSED"),"This complaint is closed.");
        String note=f.text("note",2000,!x.op.equals("rate"));
        switch(x.op){
            case "updateTicket" -> {
                permit(!resident);
                check(!old.equals("RESOLVED"),"Awaiting resident confirmation.");
                next=f.one("state","ASSIGNED","IN_PROGRESS","RESOLVED");
                long staff=f.id("staff");
                d.require("""
                    SELECT user_id FROM users WHERE user_id=? AND account_status='ACTIVE' AND
                    (EXISTS(SELECT 1 FROM properties WHERE property_id=? AND owner_id=?)
                    OR EXISTS(SELECT 1 FROM property_managers WHERE property_id=? AND manager_id=? AND active=1))
                    """,staff,p,staff,p,staff);
                d.change("""
                    UPDATE complaints SET assigned_to=?,resolution_notes=IF(?='RESOLVED',?,NULL),
                    resolved_at=IF(?='RESOLVED',NOW(),NULL) WHERE complaint_id=?
                    """,staff,next,note,next,id);
                d.notifyUser(t.id("resident_id"),"COMPLAINT","Complaint #"+id+" updated to "+next,id);
            }
            case "rate" -> {
                permit(resident && old.equals("RESOLVED"));next="CLOSED";
                d.change("UPDATE complaints SET resolution_rating=?,closed_at=NOW() WHERE complaint_id=?",f.number("rating",1,5),id);
            }
            case "reopen" -> {
                permit(resident && old.equals("RESOLVED"));
                check(t.id("eligible")==1,"The seven-day window has ended.");next="REOPENED";
                d.change("UPDATE complaints SET resolved_at=NULL,resolution_notes=NULL WHERE complaint_id=?",id);
            }
            default -> permit(resident);
        }
        d.change("UPDATE complaints SET complaint_status=? WHERE complaint_id=?",next,id);
        d.change("INSERT INTO complaint_updates(complaint_id,updated_by,previous_status,new_status,comment) VALUES(?,?,?,?,?)",id,uid,old,next,note);
    }
    public static LocalDate monday(LocalDate day){return day.minusDays(day.getDayOfWeek().getValue()-1L);}
    private void menu()throws SQLException{
        if(x.op.equals("feedback")){
            stay();long id=x.id();
            d.require("""
                SELECT menu_id FROM food_menus WHERE menu_id=? AND property_id=? AND publication_status='PUBLISHED'
                AND availability_status='AVAILABLE' AND TIMESTAMP(menu_date,serving_start_time)<=UTC_TIMESTAMP()+INTERVAL 330 MINUTE
                AND EXISTS(SELECT 1 FROM allocations WHERE resident_id=? AND property_id=? AND joining_date<=menu_date
                AND (actual_checkout_date IS NULL OR actual_checkout_date>=menu_date)) FOR UPDATE
                """,id,p,uid,p);
            d.change("INSERT INTO food_feedback(menu_id,resident_id,rating,comments) VALUES(?,?,?,?)",id,uid,f.number("rating",1,5),f.text("comments",1000,false));
            return;
        }
        permit(!resident);
        LocalDate day=f.date("day");
        if(x.op.equals("publishWeek")){
            var start=monday(day);
            d.change("UPDATE food_menus SET publication_status='PUBLISHED' WHERE property_id=? AND menu_date BETWEEN ? AND ?",p,start,start.plusDays(6));
            check(d.first("SELECT menu_id FROM food_menus WHERE property_id=? AND menu_date BETWEEN ? AND ?",p,start,start.plusDays(6))!=null,"Add a meal first.");
            broadcast(true,"Menu for the week of "+start+" is available.",start.toEpochDay());
            x.result="Weekly menu published.";return;
        }
        var start=x.time("start");var end=x.time("end");
        check(end.isAfter(start),"Serving times are out of order.");
        var meal=f.one("meal",MEALS.split(","));
        check(d.first("SELECT feedback_id FROM food_feedback JOIN food_menus USING(menu_id) WHERE property_id=? AND menu_date=? AND meal_type=? LIMIT 1",p,day,meal)==null,"Meals with ratings cannot be overwritten.");
        d.change("""
            INSERT INTO food_menus(property_id,menu_date,meal_type,food_items,serving_start_time,serving_end_time,dietary_information,availability_status)
            VALUES(?,?,?,?,?,?,?,?) AS n ON DUPLICATE KEY UPDATE food_items=n.food_items,serving_start_time=n.serving_start_time,
            serving_end_time=n.serving_end_time,dietary_information=n.dietary_information,availability_status=n.availability_status,publication_status='DRAFT'
            """,p,day,meal,f.text("items",2000,true),start,end,f.text("diet",500,false),f.one("availability","AVAILABLE","UNAVAILABLE"));
        x.result="Meal saved as a draft. Publish its week to share it.";
    }
    public static void dates(LocalDate from,LocalDate to,LocalDate back){
        check(!from.isBefore(today()) && !to.isBefore(from) && !back.isBefore(to),"Check the leave and return dates.");
    }
    private void absence()throws SQLException{
        if(x.op.equals("absence")){
            var start=f.date("start");var end=f.date("end");var back=f.date("back");dates(start,end,back);
            x.target=d.add("INSERT INTO leave_requests(resident_id,allocation_id,start_date,end_date,expected_return_date,reason,contact_number) VALUES(?,?,?,?,?,?,?)",
                uid,stay(),start,end,back,f.text("reason",500,true),f.get("phone").isEmpty()?null:f.phone("phone"));
            return;
        }
        long id=x.id();
        var row=d.require("""
            SELECT l.* FROM leave_requests l JOIN allocations a USING(allocation_id)
            WHERE leave_id=? AND a.property_id=? FOR UPDATE
            """,id,p);
        long who=row.id("resident_id");
        String old=row.str("leave_status"),state=f.one("state","APPROVED","REJECTED","COMPLETED","CANCELLED");
        if(resident)permit(who==uid && state.equals("CANCELLED") && old.equals("PENDING"));
        else permit(old.equals("PENDING") && (state.equals("APPROVED")||state.equals("REJECTED")) || old.equals("APPROVED") && state.equals("COMPLETED"));
        if(state.equals("APPROVED")){
            d.require("SELECT allocation_id FROM allocations WHERE active_resident=? AND property_id=? FOR UPDATE",who,p);
            check(d.first("SELECT leave_id FROM leave_requests WHERE resident_id=? AND leave_status='APPROVED' AND start_date<=? AND end_date>=? LIMIT 1",who,row.get("end_date"),row.get("start_date"))==null,"Leave overlaps an approved request.");
        }
        d.change("UPDATE leave_requests SET leave_status=?,reviewed_by=?,decision_reason=? WHERE leave_id=?",state,resident?null:uid,f.text("reason",500,state.equals("REJECTED")),id);
        if(!resident)d.notifyUser(who,"LEAVE","Leave request #"+id+" "+state,id);
    }
    private void visitor()throws SQLException{
        var cfg=d.require("SELECT visitor_start_time,visitor_end_time FROM property_settings WHERE property_id=?",p);
        LocalDateTime now=LocalDateTime.now(ZoneId.of("Asia/Kolkata"));
        if(x.op.equals("visit")){
            long who=resident?uid:f.id("person");
            d.require("SELECT allocation_id FROM allocations WHERE active_resident=? AND property_id=? FOR UPDATE",who,p);
            LocalDateTime time;
            try{time=LocalDateTime.parse(f.get("arrival"));}catch(DateTimeException e){throw new IllegalArgumentException("Enter the visit time.");}
            check(!time.isBefore(now.minusMinutes(1)),"Choose an upcoming visit.");
            hours(cfg,time.toLocalTime());
            x.target=d.add("""
                INSERT INTO visitors(resident_id,property_id,visitor_name,visitor_phone,visit_purpose,expected_arrival,visitor_status,approved_by)
                VALUES(?,?,?,?,?,?,?,?)
                """,who,p,f.text("visitor",120,true),f.get("phone").isBlank()?null:f.phone("phone"),f.text("purpose",300,true),time,resident?"REQUESTED":"APPROVED",resident?null:uid);
            return;
        }
        long id=x.id();var row=d.require("SELECT * FROM visitors WHERE property_id=? AND visitor_id=? FOR UPDATE",p,id);
        var state=f.one("state","APPROVED","REJECTED","CANCELLED","CHECKED_IN","CHECKED_OUT");
        var old=row.str("visitor_status");long who=row.id("resident_id");
        if(resident)permit(who==uid && state.equals("CANCELLED") && (old.equals("REQUESTED")||old.equals("APPROVED")));
        else {
            permit(switch(old){
                case "REQUESTED" -> state.equals("APPROVED")||state.equals("REJECTED");
                case "APPROVED" -> state.equals("CHECKED_IN")||state.equals("CANCELLED");
                case "CHECKED_IN" -> state.equals("CHECKED_OUT");
                default -> false;
            });
            if(state.equals("CHECKED_IN")||state.equals("APPROVED")){
                d.require("SELECT allocation_id FROM allocations WHERE active_resident=? AND property_id=?",who,p);
                if(state.equals("CHECKED_IN")){
                    hours(cfg,now.toLocalTime());
                    check(row.str("expected_arrival").startsWith(today().toString()),"Check in on the scheduled day.");
                }
            }
        }
        d.change("""
            UPDATE visitors SET visitor_status=?,approved_by=IF(?='APPROVED',?,approved_by),
            check_in_at=IF(?='CHECKED_IN',NOW(),check_in_at),check_out_at=IF(?='CHECKED_OUT',NOW(),check_out_at) WHERE visitor_id=?
            """,state,state,uid,state,state,id);
        if(!resident)d.notifyUser(who,"VISIT","Visitor request #"+id+" "+state,id);
    }
    static void hours(Row cfg,LocalTime t){
        check(!t.isBefore(LocalTime.parse(cfg.str("visitor_start_time"))) && !t.isAfter(LocalTime.parse(cfg.str("visitor_end_time"))),"Outside visiting hours.");
    }
    private void notice()throws SQLException{
        permit(!resident);
        if(x.op.equals("archiveNotice")){
            changed(d.change("UPDATE announcements SET publication_status='ARCHIVED' WHERE announcement_id=? AND property_id=? AND publication_status='PUBLISHED'",x.id(),p));return;
        }
        var expires=f.date("expires");
        check(!expires.isBefore(today()),"Select today or later.");
        var title=f.text("title",180,true);
        x.target=d.add("""
            INSERT INTO announcements(property_id,title,message,category,priority,published_by,published_at,expires_at,publication_status)
            VALUES(?,?,?,?,?,?,NOW(),?,'PUBLISHED')
            """,p,title,f.text("message",5000,true),f.one("category",TOPICS.split(",")),priority(),uid,expires.plusDays(1).atStartOfDay().minusMinutes(330));
        broadcast(false,title,x.target);
    }
    private void broadcast(boolean meal,String title,long record)throws SQLException{
        d.change("""
            INSERT INTO notifications(user_id,notification_type,title,message,related_record_id,deduplication_key)
            SELECT a.resident_id,?,'Property news',?,?,CONCAT(?,a.resident_id) FROM allocations a
            LEFT JOIN resident_preferences pref ON pref.user_id=a.resident_id WHERE a.property_id=? AND a.active_bed IS NOT NULL
            AND COALESCE(IF(?,pref.meal_alerts,pref.bulletin_alerts),1)=1
            ON DUPLICATE KEY UPDATE is_read=notifications.is_read
            """,meal?"MENU":"NOTICE",title,record,(meal?"menu":"notice")+"-"+p+"-"+record+"-",p,meal);
    }
}
