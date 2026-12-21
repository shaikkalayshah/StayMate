package com.staymate.dao;

import com.staymate.model.User;
import com.staymate.service.AccommodationService;
import com.staymate.util.Fields;
import java.sql.SQLException;
import java.util.*;
import static com.staymate.util.Fields.*;

public final class WorkspaceDao {
    private final StayDao d;
    public WorkspaceDao(StayDao dao) { d=dao; }

    private static final String COVER="""
        (SELECT image_id FROM property_images i WHERE i.property_id=p.property_id
           ORDER BY is_primary DESC,image_id LIMIT 1) cover_id
        """;
    public void listing(Map<String,Object> m,Fields f) throws SQLException {
        long p=f.id("id");
        var property=d.first("SELECT p.*,"+COVER+" FROM properties p WHERE p.property_id=? AND p.property_status='ACTIVE' AND publication_status='PUBLISHED'",p);
        if(property==null) throw new SecurityException();
        m.put("prop",property);
        media(m,p);
        m.put("options",d.list("""
            SELECT r.capacity,r.monthly_rent,r.security_deposit,r.ac_available,r.attached_bathroom,SUM(b.bed_status='AVAILABLE') free
            FROM rooms r JOIN beds b USING(room_id) WHERE r.property_id=? AND r.room_status='ACTIVE'
            GROUP BY r.capacity,r.monthly_rent,r.security_deposit,r.ac_available,r.attached_bathroom ORDER BY monthly_rent
            """,p));
        m.put("shares",d.list("SELECT DISTINCT capacity FROM rooms WHERE property_id=? AND room_status='ACTIVE' ORDER BY capacity",p));
    }

    public void discover(Map<String,Object> m,Fields f) throws SQLException {
        List<Object> args=new ArrayList<>();
        StringBuilder sql=new StringBuilder("""
            SELECT p.property_id,p.property_name,p.city,p.locality,p.property_type,p.accommodation_category,p.food_available,
             MIN(r.monthly_rent) rent,COALESCE(SUM(b.bed_status='AVAILABLE'),0) free,
             (SELECT GROUP_CONCAT(amenity_name ORDER BY amenity_name SEPARATOR ' · ') FROM property_amenities x WHERE x.property_id=p.property_id) extras,
            """).append(COVER).append("""
            FROM properties p LEFT JOIN rooms r ON p.property_id=r.property_id AND r.room_status='ACTIVE'
            LEFT JOIN beds b ON r.room_id=b.room_id WHERE p.publication_status='PUBLISHED' AND p.property_status='ACTIVE'
            """);
        if(!f.get("q").isEmpty()) { sql.append(" AND CONCAT_WS(' ',p.property_name,p.city,p.locality) LIKE ?");args.add("%"+f.text("q",150,false)+"%"); }
        if(!f.get("category").isEmpty()) { sql.append(" AND p.accommodation_category=?");args.add(f.get("category")); }
        if(!f.get("food").isEmpty()) { sql.append(" AND p.food_available=?");args.add(f.number("food",0,1)); }
        if(!f.get("sharing").isEmpty()) { sql.append(" AND r.capacity=?");args.add(f.number("sharing",1,6)); }
        if(!f.get("min").isEmpty()) { sql.append(" AND r.monthly_rent>=?");args.add(f.amount("min")); }
        if(!f.get("max").isEmpty()) { sql.append(" AND r.monthly_rent<=?");args.add(f.amount("max")); }
        for(String amenity:f.values().getOrDefault("amenity",new String[0])) {
            if(amenity.isBlank()) continue;
            sql.append(" AND EXISTS(SELECT 1 FROM property_amenities a WHERE a.property_id=p.property_id AND a.amenity_name=?)");
            args.add(amenity);
        }
        sql.append(" GROUP BY p.property_id");
        if(f.yes("available")) sql.append(" HAVING free>0");
        sql.append(" ORDER BY ").append(switch(f.get("sort")) {
            case "low" -> "rent IS NULL,rent ASC";
            case "high" -> "rent DESC";
            case "free" -> "free DESC";
            default -> "p.created_at DESC";
        }).append(",p.property_id DESC");
        page(m,f,"listings",sql.toString(),args.toArray());
    }
    private void page(Map<String,Object> m,Fields f,String key,String query,Object... values) throws SQLException {
        int page=f.get("page").isEmpty()?1:f.number("page",1,100000);
        var rows=d.list(query+" LIMIT 21 OFFSET "+((page-1)*20),values);
        m.put("pageNo",page);
        m.put("more",rows.size()>20);
        m.put(key,rows.subList(0,Math.min(20,rows.size())));
    }
    private void media(Map<String,Object> m,long p) throws SQLException {
        m.put("photos",d.list("SELECT image_id,is_primary FROM property_images WHERE property_id=? ORDER BY is_primary DESC,image_id",p));
        m.put("extras",d.list("SELECT amenity_name FROM property_amenities WHERE property_id=? ORDER BY amenity_name",p).stream().map(x->x.str("amenity_name")).toList());
    }

    public void resident(Map<String,Object> m,long uid) throws SQLException {
        m.put("profile",d.first("SELECT * FROM resident_profiles WHERE user_id=?",uid));
        m.put("requests",d.list("""
            SELECT a.*,p.property_name,b.bed_number,DATE_FORMAT(CONVERT_TZ(a.reservation_expires_at,'+00:00','+05:30'),'%d %b %Y %H:%i') deadline
            FROM accommodation_requests a JOIN properties p USING(property_id) LEFT JOIN beds b ON b.bed_id=a.reserved_bed_id
            WHERE a.resident_id=? ORDER BY a.request_id DESC LIMIT 20
            """,uid));
        m.put("history",d.list("""
            SELECT a.*,p.property_name,b.bed_number,r.room_number,p.house_rules FROM allocations a JOIN properties p USING(property_id)
            JOIN beds b ON b.bed_id=a.bed_id JOIN rooms r ON r.room_id=b.room_id
            WHERE a.resident_id=? ORDER BY a.allocation_id DESC LIMIT 20
            """,uid));
        m.put("exits",d.list("""
            SELECT q.*,s.refund_due,s.rent_credit,s.rent_due FROM checkout_requests q LEFT JOIN checkout_settlements s USING(checkout_request_id)
            WHERE q.resident_id=? ORDER BY q.checkout_request_id DESC LIMIT 10
            """,uid));
        m.put("bills",d.list("SELECT invoice_number,billing_month,outstanding_amount,invoice_status FROM invoices WHERE resident_id=? ORDER BY invoice_id DESC LIMIT 12",uid));
        m.put("news",d.list("SELECT message FROM notifications WHERE user_id=? AND is_read=0 ORDER BY notification_id DESC LIMIT 20",uid));
    }

    private static final String BALANCE="""
        (SELECT COALESCE(SUM(i.outstanding_amount),0) FROM invoices i WHERE i.property_id=a.property_id AND i.resident_id=a.resident_id AND i.invoice_status<>'CANCELLED') balance
        """;
    private static void addOccupancy(StayDao.Row row) {
        var pct=com.staymate.service.ReportPeriod.percent(java.math.BigDecimal.valueOf(row.id("occupied")),
            java.math.BigDecimal.valueOf(row.id("beds")));
        row.put("occupancyLabel",pct.stripTrailingZeros().toPlainString());
    }

    public void staff(Map<String,Object> m,User u,long p,String tab,Fields f) throws SQLException {
        boolean owner=u.role().equals("OWNER");
        var portfolio=d.list("""
            SELECT p.property_id,p.property_name,p.city,p.property_type,p.publication_status,
            COUNT(DISTINCT r.room_id) rooms,COUNT(b.bed_id) beds,COALESCE(SUM(b.bed_status='OCCUPIED'),0) occupied,
            (SELECT GROUP_CONCAT(u.full_name SEPARATOR ', ') FROM property_managers pm JOIN users u ON pm.manager_id=u.user_id
             WHERE pm.active=1 AND pm.property_id=p.property_id) managers
            FROM properties p LEFT JOIN rooms r ON r.property_id=p.property_id AND r.room_status<>'ARCHIVED'
            LEFT JOIN beds b ON b.room_id=r.room_id WHERE p.property_status='ACTIVE' AND
            """+(owner?"p.owner_id=?":"EXISTS(SELECT 1 FROM property_managers g WHERE g.property_id=p.property_id AND g.manager_id=? AND g.active=1)")+
            " GROUP BY p.property_id ORDER BY p.property_id DESC LIMIT 100",u.id());
        portfolio.forEach(WorkspaceDao::addOccupancy);
        m.put("portfolio",portfolio);
        if(!owner && Set.of("settings","new").contains(tab)) throw new SecurityException();
        if(p==0 || tab.equals("new")) return;
        var property=d.require("""
            SELECT p.*,s.rent_due_day,s.default_notice_period_days,s.reservation_expiry_hours
            FROM properties p JOIN property_settings s USING(property_id) WHERE p.property_id=? AND p.property_status='ACTIVE'
            """,p);
        m.put("prop",property);
        m.put("stats",d.require("""
            SELECT COUNT(DISTINCT r.room_id) rooms,COUNT(b.bed_id) beds,
            COALESCE(SUM(b.bed_status='OCCUPIED'),0) occupied,COALESCE(SUM(b.bed_status='AVAILABLE'),0) free,
            COALESCE(SUM(b.bed_status='RESERVED'),0) reserved,COALESCE(SUM(b.bed_status='MAINTENANCE'),0) repairs,
            (SELECT COUNT(*) FROM accommodation_requests WHERE property_id=? AND request_status='PENDING') pending,
            (SELECT COUNT(*) FROM allocations WHERE property_id=? AND allocation_status='NOTICE_PERIOD') departures
            FROM rooms r LEFT JOIN beds b USING(room_id) WHERE r.property_id=? AND r.room_status<>'ARCHIVED'
            """,p,p,p));
        addOccupancy((StayDao.Row)m.get("stats"));
        if(tab.equals("settings")) {
            media(m,p);
            m.put("managers",d.list("SELECT m.manager_id,u.full_name FROM property_managers m JOIN users u ON u.user_id=m.manager_id WHERE m.property_id=? AND m.active=1",p));
        }
        if(tab.equals("rooms")) {
            var rooms=d.list("SELECT * FROM rooms WHERE property_id=? AND room_status<>'ARCHIVED' ORDER BY floor_number,room_number LIMIT 200",p);
            var beds=d.list("SELECT * FROM beds WHERE property_id=? ORDER BY bed_id",p);
            for(var room:rooms) room.put("slots",beds.stream().filter(b->b.id("room_id")==room.id("room_id")).toList());
            m.put("rooms",rooms);
        }
        if(tab.equals("requests") || tab.equals("residents")) {
            m.put("available",d.list("""
                SELECT b.bed_id,b.bed_number,r.capacity,r.monthly_rent,r.security_deposit FROM beds b JOIN rooms r USING(room_id)
                WHERE b.property_id=? AND b.bed_status='AVAILABLE' AND r.room_status='ACTIVE' ORDER BY r.floor_number,b.bed_number
                """,p));
            String q="%"+f.get("q")+"%",state=f.get("state");
            if(tab.equals("requests")) page(m,f,"requests","""
                SELECT a.*,u.full_name,u.phone,u.email,b.bed_number,r.monthly_rent,r.security_deposit,
                DATE_FORMAT(CONVERT_TZ(a.reservation_expires_at,'+00:00','+05:30'),'%d %b %Y %H:%i') deadline
                FROM accommodation_requests a JOIN users u ON u.user_id=a.resident_id
                LEFT JOIN beds b ON b.bed_id=a.reserved_bed_id LEFT JOIN rooms r ON r.room_id=b.room_id
                WHERE a.property_id=? AND (?='' OR a.request_status=?) AND CONCAT_WS(' ',u.full_name,u.email,u.phone) LIKE ?
                ORDER BY a.request_status IN ('APPROVED','PENDING') DESC,a.request_id DESC
                """,p,state,state,q);
            else page(m,f,"directory","""
                SELECT a.*,u.full_name,u.phone,u.email,b.bed_number,r.room_number,pr.occupation,pr.organization_name,pr.verification_status,
                pr.emergency_contact_name,pr.emergency_contact_phone,
                """+BALANCE+"""
                FROM allocations a JOIN users u ON a.resident_id=u.user_id JOIN beds b ON a.bed_id=b.bed_id
                JOIN rooms r ON r.room_id=b.room_id LEFT JOIN resident_profiles pr ON pr.user_id=u.user_id AND a.active_resident IS NOT NULL
                WHERE a.property_id=? AND (?='' OR a.allocation_status=?) AND CONCAT_WS(' ',u.full_name,u.email,u.phone,b.bed_number) LIKE ?
                ORDER BY
                """+(f.get("sort").equals("name")?"u.full_name,a.allocation_id DESC":"a.allocation_id DESC"),p,state,state,q);
        }
        if(tab.equals("departures")) {
            page(m,f,"departures","""
                SELECT q.*,a.notice_period_days,a.agreed_security_deposit,u.full_name,b.bed_number,
                s.refund_due,s.rent_credit,s.refunded,s.deduction,
                """+BALANCE+"""
                FROM checkout_requests q JOIN allocations a ON q.allocation_id=a.allocation_id JOIN users u ON u.user_id=q.resident_id
                JOIN beds b ON b.bed_id=a.bed_id LEFT JOIN checkout_settlements s USING(checkout_request_id)
                WHERE a.property_id=? ORDER BY q.request_status='PENDING' DESC,q.checkout_request_id DESC
                """,p);
            var service=new AccommodationService(d);
            for(var row:(List<StayDao.Row>)m.get("departures")) row.put("held",service.held(row.id("allocation_id")));
        }
    }
}
