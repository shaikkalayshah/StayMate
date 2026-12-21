package com.staymate.service;

import com.staymate.dao.StayDao;
import com.staymate.dao.StayDao.Row;
import com.staymate.util.Fields;
import java.sql.SQLException;
import java.util.*;
import static com.staymate.util.Fields.check;

public final class PropertyService {
    public static final List<String> AMENITIES=List.of("Wi-Fi","Air conditioning","Laundry","Drinking water","Hot water",
        "Parking","Power backup","Housekeeping","CCTV in common areas","Lift","Study area","Gym","Refrigerator");
    private final StayDao d;
    public PropertyService(StayDao dao) { d=dao; }

    public long save(long owner,long property,Fields f) throws SQLException {
        boolean create=property==0;
        if(create) {
            d.require("SELECT user_id FROM users WHERE user_id=? FOR UPDATE",owner);
            check(d.count("SELECT COUNT(*) n FROM properties WHERE owner_id=? AND property_status='ACTIVE'",owner)<10,
                    "You can manage up to ten active properties.");
        }
        int floors=f.number("floors",1,200);
        check(d.first("SELECT room_id FROM rooms WHERE property_id=? AND room_status<>'ARCHIVED' AND floor_number>? LIMIT 1",property,floors)==null,
                "An existing room is on a higher floor.");
        check(f.get("pin").matches("[0-9]{6}"),"Enter a six-digit PIN code.");
        for(String key:List.of("arrival","departure"))
            check(f.get(key).matches("([01][0-9]|2[0-3]):[0-5][0-9](:[0-5][0-9])?"),"Check the arrival and departure times.");
        String fields="""
            property_name=?,property_type=?,accommodation_category=?,address_line=?,locality=?,city=?,state=?,
            pin_code=?,total_floors=?,contact_phone=?,contact_email=?,food_available=?,description=?,house_rules=?,
            check_in_time=?,check_out_time=?,check_in_requirements=?
            """;
        Object[] args={f.text("name",150,true),f.one("type","PG","HOSTEL","CO_LIVING","SHARED_ACCOMMODATION"),
            f.one("category","MEN","WOMEN","MIXED"),f.text("address",255,true),f.text("locality",120,true),
            f.text("city",100,true),f.text("state",100,true),f.get("pin"),floors,
            f.get("phone").isEmpty()?null:f.phone("phone"),f.get("email").isEmpty()?null:AuthenticationService.email(f.get("email")),
            f.yes("food"),f.text("description",3000,false),f.text("rules",3000,false),f.get("arrival"),f.get("departure"),
            f.text("requirements",1500,false),create?owner:property};
        if(create) {
            property=d.add("INSERT INTO properties SET "+fields+",owner_id=?",args);
            d.change("INSERT INTO property_settings(property_id) VALUES(?)",property);
        } else d.change("UPDATE properties SET "+fields+" WHERE property_id=?",args);
        d.change("DELETE FROM property_amenities WHERE property_id=?",property);
        for(String a:new LinkedHashSet<>(Arrays.asList(f.values().getOrDefault("amenity",new String[0])))) {
            check(AMENITIES.contains(a),"Unknown amenity.");
            d.change("INSERT INTO property_amenities(property_id,amenity_name) VALUES(?,?)",property,a);
        }
        d.change("UPDATE property_settings SET reservation_expiry_hours=?,default_notice_period_days=?,rent_due_day=? WHERE property_id=?",
            f.number("expiry",1,720),f.number("notice",0,365),f.number("due",1,28),property);
        return property;
    }

    public void manage(String op,long p,Fields f,byte[] picture) throws SQLException {
        switch(op) {
            case "publish","unpublish" -> d.change("UPDATE properties SET publication_status=? WHERE property_id=?",
                    op.equals("publish")?"PUBLISHED":"UNPUBLISHED",p);
            case "archive" -> {
                check(d.first("SELECT allocation_id FROM allocations WHERE property_id=? AND active_bed IS NOT NULL LIMIT 1",p)==null
                    && d.first("SELECT request_id FROM accommodation_requests WHERE property_id=? AND request_status IN ('PENDING','APPROVED') LIMIT 1",p)==null,
                    "Resolve all open requests and check out active residents before archiving.");
                check(d.first("SELECT invoice_id FROM invoices WHERE property_id=? AND invoice_status<>'CANCELLED' AND outstanding_amount>0 LIMIT 1",p)==null
                    && d.first("SELECT s.checkout_request_id FROM checkout_settlements s JOIN checkout_requests q USING(checkout_request_id) JOIN allocations a USING(allocation_id) WHERE a.property_id=? AND s.refund_due>0 LIMIT 1",p)==null,
                    "Resolve outstanding rent and deposit refunds before archiving.");
                d.change("UPDATE properties SET publication_status='UNPUBLISHED',property_status='ARCHIVED' WHERE property_id=?",p);
                d.change("UPDATE property_managers SET active=0 WHERE property_id=?",p);
            }
            case "assign" -> {
                var manager=d.first("SELECT user_id FROM users WHERE email=? AND role='MANAGER' AND account_status='ACTIVE'",AuthenticationService.email(f.get("email")));
                check(manager!=null,"No active manager matches that email.");
                d.change("INSERT INTO property_managers(property_id,manager_id) VALUES(?,?) ON DUPLICATE KEY UPDATE active=1,assigned_at=NOW()",p,manager.id("user_id"));
            }
            case "revoke" -> d.change("UPDATE property_managers SET active=0 WHERE property_id=? AND manager_id=?",p,f.id("manager"));
            case "upload" -> {
                long count=d.count("SELECT COUNT(*) n FROM property_images WHERE property_id=?",p);
                check(picture!=null && count<10,"A property can have up to ten photos.");
                long id=d.add("INSERT INTO property_images(property_id,image_path,is_primary) VALUES(?,?,?)",p,UUID.randomUUID()+".jpg",count==0);
                d.change("INSERT INTO property_photo_data(image_id,jpeg) VALUES(?,?)",id,picture);
            }
            case "cover","removePhoto" -> {
                long id=f.id("photo");
                d.require("SELECT image_id FROM property_images WHERE property_id=? AND image_id=?",p,id);
                if(op.equals("removePhoto")) d.change("DELETE FROM property_images WHERE property_id=? AND image_id=?",p,id);
                else {
                    d.change("UPDATE property_images SET is_primary=0 WHERE property_id=?",p);
                    d.change("UPDATE property_images SET is_primary=1 WHERE property_id=? AND image_id=?",p,id);
                }
            }
            default -> throw new IllegalArgumentException("Unknown property action.");
        }
    }

    public static String bedLabel(String room,int slot) {
        check(slot>=0 && slot<6,"Invalid bed position.");
        return room+"-"+(char)('A'+slot);
    }

    public void room(long p,Fields f,Row property) throws SQLException {
        String number=f.text("number",20,true);
        int floor=f.number("floor",0,(int)property.id("total_floors"));
        var rent=f.amount("rent");
        var deposit=f.amount("deposit");
        var description=f.text("description",1000,false);
        if(f.get("room").isEmpty()) {
            check(d.count("SELECT COUNT(*) n FROM rooms WHERE property_id=? AND room_status<>'ARCHIVED'",p)<200,"Room limit reached.");
            int capacity=f.number("capacity",1,6);
            long id=d.add("""
                INSERT INTO rooms(property_id,room_number,floor_number,capacity,monthly_rent,security_deposit,ac_available,attached_bathroom,description)
                VALUES(?,?,?,?,?,?,?,?,?)
                """,p,number,floor,capacity,rent,deposit,f.yes("ac"),f.yes("bath"),description);
            for(int i=0;i<capacity;i++)
                d.change("INSERT INTO beds(room_id,property_id,bed_number) VALUES(?,?,?)",id,p,bedLabel(number,i));
        } else {
            long id=f.id("room");
            Row room=d.require("SELECT room_number,capacity FROM rooms WHERE property_id=? AND room_id=? AND room_status<>'ARCHIVED' FOR UPDATE",p,id);
            check(room.str("room_number").equals(number),"Room numbers are permanent for historical records.");
            d.change("""
                UPDATE rooms SET floor_number=?,monthly_rent=?,security_deposit=?,ac_available=?,attached_bathroom=?,description=?
                WHERE property_id=? AND room_id=?
                """,floor,rent,deposit,f.yes("ac"),f.yes("bath"),description,p,id);
        }
    }

    public void availability(long p,Fields f,boolean owner) throws SQLException {
        if(!f.get("bed").isEmpty()) {
            String status=f.one("status","AVAILABLE","MAINTENANCE");
            check(d.change("""
                UPDATE beds b JOIN rooms r ON b.room_id=r.room_id SET b.bed_status=?
                WHERE b.property_id=? AND b.bed_id=? AND b.bed_status IN ('AVAILABLE','MAINTENANCE') AND r.room_status='ACTIVE'
                """,status,p,f.id("bed"))==1,"Bed is reserved, occupied or the room is closed.");
            return;
        }
        String status=f.one("status","MAINTENANCE","ACTIVE","ARCHIVED");
        check(owner || !status.equals("ARCHIVED"),"Only the owner may archive a room.");
        long room=f.id("room");
        var old=d.require("SELECT room_status FROM rooms WHERE room_id=? AND property_id=? AND room_status<>'ARCHIVED' FOR UPDATE",room,p);
        check(d.first("SELECT bed_id FROM beds WHERE room_id=? AND bed_status IN ('OCCUPIED','RESERVED') LIMIT 1",room)==null,
                "Cannot close a room with occupied or reserved beds.");
        if(status.equals("ACTIVE")) check(old.str("room_status").equals("MAINTENANCE"),"Room is already active.");
        d.change("UPDATE rooms SET room_status=? WHERE room_id=?",status,room);
        d.change("UPDATE beds SET bed_status=? WHERE room_id=?",status.equals("ACTIVE")?"AVAILABLE":"MAINTENANCE",room);
    }
}
