package com.staymate.service;

import com.staymate.dao.StayDao;
import com.staymate.model.User;
import com.staymate.util.Fields;
import java.sql.*;
import static com.staymate.util.Fields.*;

public final class StayService {
    private final StayDao d;
    private final PropertyService inventory;
    private final AccommodationService stays;
    public StayService(StayDao dao) {
        d=dao;
        inventory=new PropertyService(d);
        stays=new AccommodationService(d);
    }
    public record Result(long property,String tab,String message) {}

    public Result execute(User u,Fields f,byte[] image) throws SQLException {
        String op=f.get("op"),tab="overview",message="Changes saved.";
        long user=u.id(),p=0;
        boolean owner=u.role().equals("OWNER");
        if(u.role().equals("RESIDENT")) {
            switch(op) {
                case "apply" -> { stays.apply(user,f); message="Request submitted. The property team will review it."; }
                case "cancel" -> stays.cancel(user,f.id("request"));
                case "leave" -> stays.leave(user,f);
                case "read" -> d.change("UPDATE notifications SET is_read=1,read_at=NOW() WHERE user_id=? AND is_read=0",user);
                case "avatar" -> d.change("INSERT INTO resident_photo_data(user_id,jpeg) VALUES(?,?) AS incoming ON DUPLICATE KEY UPDATE jpeg=incoming.jpeg",user,image);
                case "removeAvatar" -> d.change("DELETE FROM resident_photo_data WHERE user_id=?",user);
                case "profile" -> {
                    var dob=f.get("dob").isEmpty()?null:f.date("dob");
                    check(dob==null || dob.isBefore(today()),"Check your date of birth.");
                    d.change("""
                        INSERT INTO resident_profiles(user_id,date_of_birth,occupation,organization_name,permanent_address,emergency_contact_name,emergency_contact_phone)
                        VALUES(?,?,?,?,?,?,?) AS incoming ON DUPLICATE KEY UPDATE date_of_birth=incoming.date_of_birth,
                        occupation=incoming.occupation,organization_name=incoming.organization_name,permanent_address=incoming.permanent_address,
                        emergency_contact_name=incoming.emergency_contact_name,emergency_contact_phone=incoming.emergency_contact_phone
                        """,user,dob,f.one("occupation","STUDENT","EMPLOYEE","JOB_SEEKER","INTERN","OTHER"),
                        f.text("organization",180,false),f.text("address",1000,true),f.text("contact",120,true),f.phone("phone"));
                }
                default -> throw new SecurityException();
            }
        } else if(op.equals("create") && owner) {
            p=inventory.save(user,0,f);
            tab="settings";
            message="Property created as a draft. Add rooms before sharing the listing.";
        } else {
            p=f.id("propertyId");
            var property=d.require("SELECT * FROM properties WHERE property_id=? AND property_status='ACTIVE' FOR UPDATE",p);
            if(owner ? property.id("owner_id")!=user : !u.role().equals("MANAGER") ||
                    d.first("SELECT manager_id FROM property_managers WHERE property_id=? AND manager_id=? AND active=1 FOR UPDATE",p,user)==null)
                throw new SecurityException();
            switch(op) {
                case "availability" -> { inventory.availability(p,f,owner);tab="rooms"; }
                case "approve","reject" -> { stays.decide(p,user,f,op.equals("approve"));tab="requests"; }
                case "checkin" -> { stays.checkIn(p,user,f);tab="residents";message="Resident checked in. Initial invoice created."; }
                case "transfer" -> { stays.transfer(p,user,f);tab="residents";message="Transfer complete. The new rent applies to future invoices."; }
                case "finish","decline" -> { stays.finish(p,user,f,op.equals("decline"),owner);tab="departures"; }
                default -> {
                    if(!owner) throw new SecurityException();
                    tab="settings";
                    if(op.equals("edit")) inventory.save(user,p,f);
                    else if(op.equals("room")) { inventory.room(p,f,property);tab="rooms"; }
                    else inventory.manage(op,p,f,image);
                }
            }
        }
        d.change("INSERT INTO audit_logs(user_id,property_id,action_type,entity_type,entity_id,safe_change_summary) VALUES(?,?,?,?,?,?)",
                user,p==0?null:p,op,p==0?"ACCOUNT":"PROPERTY",p==0?user:p,"StayMate operation completed");
        return new Result(op.equals("archive")?0:p,op.equals("archive")?"overview":tab,message);
    }
}
