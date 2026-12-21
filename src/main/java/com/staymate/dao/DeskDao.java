package com.staymate.dao;

import com.staymate.service.*;
import com.staymate.model.User;
import com.staymate.util.Fields;
import java.time.*;
import java.util.*;
import java.sql.SQLException;
import static com.staymate.util.Fields.*;

/** Query scopes are derived from the authenticated user and the already checked property. */
public final class DeskDao {
    private final StayDao d;
    private final Fields f;
    private final User user;
    private final boolean resident,owner;
    private final long scope;
    private long p;
    private final Map<String,Object> m;
    private final String tab;
    private final String where;
    private final String state,category,room;
    private static final String LIVE=" publication_status='PUBLISHED' AND published_at<=NOW() AND (expires_at IS NULL OR expires_at>NOW()) ";
    public DeskDao(StayDao d,Fields f,User u,long property,Map<String,Object> model,String section){
        this.d=d;this.f=f;user=u;p=property;m=model;tab=section;
        resident=u.role().equals("RESIDENT");owner=u.role().equals("OWNER");
        scope=resident?u.id():p;where=resident?"resident_id=?":"property_id=?";
        state=f.get("state");category=f.get("category");room=f.get("room");
    }
    public void load()throws SQLException{
        if(resident){
            var a=d.first("SELECT * FROM allocations WHERE active_resident=?",scope);
            p=a==null?0:a.id("property_id");
            m.put("living",a!=null);
            if(a!=null)m.put("held",new AccommodationService(d).held(a.id("allocation_id")));
            reminders();
            m.put("unread",d.count("SELECT COUNT(*) n FROM notifications WHERE user_id=? AND is_read=0",scope));
        }
        m.put("tenant",resident);m.put("owner",owner);m.put("tab",tab);m.put("section",Operations.TABS.contains(tab));
        m.put("suffix",resident?"":"&propertyId="+p);m.put("uid",user.id());
        m.put("methods",BillingService.METHODS);m.put("kinds",BillingService.EXPENSES);
        m.put("categories",CommunityService.CATEGORIES);m.put("topics",CommunityService.TOPICS);m.put("meals",CommunityService.MEALS);
        if(!resident && p==0)return;
        if(!owner && Set.of("policy","expenses").contains(tab) || !resident && Set.of("inbox","account").contains(tab))throw new SecurityException();
        if(tab.equals("policy")||tab.equals("visits")||tab.equals("rooms"))
            m.put("policy",d.first("SELECT * FROM property_settings WHERE property_id=?",p));
        switch(tab){
            case "overview" -> summary();
            case "rent","payments" -> finance();
            case "expenses" -> expenses();
            case "deposits" -> deposits();
            case "complaints" -> tickets();
            case "menu" -> menu();
            case "absences" -> page("""
                    SELECT l.*,u.full_name,b.bed_number FROM leave_requests l JOIN users u ON l.resident_id=u.user_id
                    JOIN allocations a ON a.allocation_id=l.allocation_id JOIN beds b ON b.bed_id=a.bed_id WHERE a.
                    """.strip()+where+" ORDER BY l.leave_status IN ('PENDING','APPROVED') DESC,l.start_date DESC,l.leave_id DESC",scope);
            case "visits" -> {
                if(!resident)m.put("persons",d.list("SELECT u.user_id,u.full_name,b.bed_number FROM allocations a JOIN users u ON a.active_resident=u.user_id JOIN beds b ON a.bed_id=b.bed_id WHERE a.property_id=? ORDER BY u.full_name",p));
                page("""
                    SELECT v.*,u.full_name,CONVERT_TZ(check_in_at,'+00:00','+05:30') entered,CONVERT_TZ(check_out_at,'+00:00','+05:30') departed
                    FROM visitors v JOIN users u ON v.resident_id=u.user_id WHERE v.
                    """.strip()+where+" ORDER BY visitor_status='CHECKED_IN' DESC,expected_arrival DESC,visitor_id DESC",scope);
            }
            case "notices" -> page("SELECT *,CONVERT_TZ(published_at,'+00:00','+05:30') published,CONVERT_TZ(expires_at,'+00:00','+05:30') expiry FROM announcements WHERE property_id=? "+(resident?"AND "+LIVE:"")+" ORDER BY published_at DESC,announcement_id DESC",p);
            case "inbox" -> page("SELECT *,CONVERT_TZ(created_at,'+00:00','+05:30') sent FROM notifications WHERE user_id=? ORDER BY notification_id DESC",scope);
            case "account" -> m.put("prefs",d.first("SELECT * FROM resident_preferences WHERE user_id=?",scope));
        }
    }
    private List<StayDao.Row> page(String sql,Object... args)throws SQLException{
        int page=f.get("page").isEmpty()?1:f.number("page",1,100000);
        boolean export=f.yes("export") && owner && Set.of("rent","expenses").contains(tab);
        var list=d.list(sql+(export?"":" LIMIT 16 OFFSET "+(page-1)*15),args);
        m.put("number",page);m.put("more",!export && list.size()>15);
        if(!export && list.size()>15)list.remove(15);
        m.put("rows",list);return list;
    }
    private void reminders()throws SQLException{
        d.change("""
            INSERT INTO notifications(user_id,notification_type,title,message,related_record_id,deduplication_key)
            SELECT resident_id,'RENT','Rent reminder',CONCAT('Balance INR ',outstanding_amount,' due ',due_date),invoice_id,CONCAT('due-',invoice_id)
            FROM invoices WHERE resident_id=? AND invoice_status<>'CANCELLED' AND outstanding_amount>0 AND due_date<=?
            ON DUPLICATE KEY UPDATE is_read=notifications.is_read
            """,scope,today().plusDays(3));
        d.change("""
            INSERT INTO notifications(user_id,notification_type,title,message,related_record_id,deduplication_key)
            SELECT resident_id,'RESERVATION','Reservation reminder','Your reservation expires in less than 24 hours.',request_id,CONCAT('expiry-',request_id)
            FROM accommodation_requests WHERE resident_id=? AND request_status='APPROVED' AND reservation_expires_at BETWEEN NOW() AND NOW()+INTERVAL 24 HOUR
            ON DUPLICATE KEY UPDATE is_read=notifications.is_read
            """,scope);
    }
    private void summary()throws SQLException{
        m.put("money",d.require("SELECT COALESCE(SUM(outstanding_amount),0.00) balance,MIN(IF(outstanding_amount>0,due_date,NULL)) due FROM invoices WHERE "+where+" AND invoice_status<>'CANCELLED'",scope));
        if(!resident){
            m.put("waiting",d.count("SELECT COUNT(*) n FROM payments t JOIN invoices i USING(invoice_id) WHERE i.property_id=? AND verification_status='PENDING_VERIFICATION'",p));
        } else {
            m.put("lastPayment",d.first("SELECT amount,verification_status FROM payments WHERE resident_id=? ORDER BY payment_id DESC LIMIT 1",scope));
            m.put("refunds",d.require("SELECT COALESCE(SUM(s.refund_due),0.00) due FROM checkout_requests q JOIN checkout_settlements s USING(checkout_request_id) WHERE q.resident_id=?",scope).money("due"));
            m.put("upcoming",d.first("SELECT start_date,end_date,leave_status FROM leave_requests WHERE resident_id=? AND end_date>=? AND leave_status IN ('APPROVED','PENDING') ORDER BY start_date LIMIT 1",scope,today()));
            m.put("todayMeals",d.list("SELECT meal_type,food_items,serving_start_time FROM food_menus WHERE property_id=? AND publication_status='PUBLISHED' AND availability_status='AVAILABLE' AND menu_date=? ORDER BY meal_type",p,today()));
            m.put("headlines",d.list("SELECT title,priority FROM announcements WHERE property_id=? AND "+LIVE+" ORDER BY published_at DESC LIMIT 3",p));
        }
        m.put("openTickets",d.count("SELECT COUNT(*) n FROM complaints WHERE "+where+" AND complaint_status NOT IN ('CLOSED','RESOLVED')",scope));
    }
    /** A receipt is scoped to the signed-in resident or the authorized property. */
    public StayDao.Row verifiedReceipt(long paymentId) throws SQLException {
        return d.first("""
            SELECT t.receipt_number,t.amount,t.payment_method,t.payment_date,t.transaction_reference,
                   DATE_FORMAT(CONVERT_TZ(t.verified_at,'+00:00','+05:30'),'%d %b %Y, %H:%i:%s') AS verified,
                   v.full_name AS verifier,u.full_name,p.property_name,p.address_line,p.city,
                   i.invoice_number,DATE_FORMAT(i.billing_month,'%M %Y') AS period_name,r.room_number,b.bed_number
            FROM payments t JOIN invoices i ON i.invoice_id=t.invoice_id AND i.resident_id=t.resident_id
            JOIN users u ON u.user_id=i.resident_id LEFT JOIN users v ON v.user_id=t.verified_by
            JOIN properties p ON p.property_id=i.property_id
            JOIN allocations a ON a.allocation_id=i.allocation_id
            JOIN beds b ON b.bed_id=a.bed_id JOIN rooms r ON r.room_id=b.room_id
            WHERE t.payment_id=? AND t.verification_status='VERIFIED' AND t.receipt_number IS NOT NULL
            """ + " AND i." + where, paymentId,scope);
    }
    private void finance()throws SQLException{
        m.put("month",YearMonth.from(today()));
        boolean rent=tab.equals("rent");
        String month=f.get("month");String q="%"+f.get("q")+"%";String due=f.get("due");
        String fields=rent?"":",t.*,v.full_name verifier,CONVERT_TZ(t.verified_at,'+00:00','+05:30') verified";
        String join=rent?"":" JOIN payments t ON t.invoice_id=i.invoice_id LEFT JOIN users v ON v.user_id=t.verified_by ";
        String status=rent?"i.invoice_status":"t.verification_status";
        String order=rent?"i.billing_month DESC,i.invoice_id DESC":"t.verification_status='PENDING_VERIFICATION' DESC,t.payment_id DESC";
        var rows=page("""
            SELECT i.*,u.full_name,p.property_name,p.address_line,p.city,b.bed_number,r.room_number
            """+fields+" FROM invoices i "+join+"""
            JOIN users u ON u.user_id=i.resident_id JOIN properties p ON i.property_id=p.property_id
            JOIN allocations a ON a.allocation_id=i.allocation_id JOIN beds b ON b.bed_id=a.bed_id JOIN rooms r ON b.room_id=r.room_id
            WHERE i.
            """.stripTrailing()+where+" AND (?='' OR "+status+"=?) AND (?='' OR r.room_number=?) AND (?='' OR DATE_FORMAT(i.billing_month,'%Y-%m')=?) AND (?='' OR CAST(i.due_date AS CHAR)=?) AND CONCAT_WS(' ',u.full_name,i.invoice_number,p.property_name) LIKE ? ORDER BY "+order,
            scope,state,state,room,room,month,month,due,due,q);
        if(rent && !f.yes("export"))for(var i:rows)i.put("events",d.list("SELECT * FROM billing_events WHERE invoice_id=? ORDER BY event_id",i.id("invoice_id")));
    }
    private void expenses()throws SQLException{
        var month=f.get("month").isEmpty()?YearMonth.from(today()):BillingService.month(f.get("month"));
        var start=month.atDay(1);var end=month.atEndOfMonth();m.put("month",month);
        var income=d.require("SELECT COALESCE(SUM(t.amount),0.00) total FROM payments t JOIN invoices i USING(invoice_id) WHERE i.property_id=? AND t.verification_status='VERIFIED' AND t.payment_date BETWEEN ? AND ?",p,start,end).money("total");
        var costs=d.require("SELECT COALESCE(SUM(amount),0.00) total FROM expenses WHERE property_id=? AND expense_date BETWEEN ? AND ?",p,start,end).money("total");
        m.put("income",income);m.put("costs",costs);m.put("net",income.subtract(costs));
        page("SELECT e.*,u.full_name FROM expenses e JOIN users u ON u.user_id=e.recorded_by WHERE property_id=? AND expense_date BETWEEN ? AND ? AND (?='' OR category=?) ORDER BY expense_date DESC,expense_id DESC",p,start,end,category,category);
    }
    private void deposits()throws SQLException{
        var service=new AccommodationService(d);
        var stays=page("""
            SELECT a.*,u.full_name,b.bed_number,p.property_name,s.refund_due,s.deduction,s.refunded,s.notes
            FROM allocations a JOIN users u ON a.resident_id=u.user_id JOIN properties p USING(property_id) JOIN beds b ON b.bed_id=a.bed_id
            LEFT JOIN checkout_requests q ON q.allocation_id=a.allocation_id AND q.request_status='COMPLETED'
            LEFT JOIN checkout_settlements s USING(checkout_request_id) WHERE a.allocation_status<>'TRANSFERRED' AND a.
            """.stripTrailing()+where+" ORDER BY a.allocation_id DESC",scope);
        for(var a:stays){
            var held=service.held(a.id("allocation_id"));var left=a.money("agreed_security_deposit").subtract(held);
            a.put("held",held);a.put("leftover",left);
            a.put("stage",a.get("active_bed")!=null?(left.signum()<=0?"HELD":held.signum()==0?"PENDING":"PARTIALLY_PAID"):
                held.signum()>0?"REFUND_PENDING":a.money("refunded")!=null && a.money("refunded").signum()>0?"REFUNDED":"SETTLED");
            a.put("entries",d.list("""
                WITH RECURSIVE chain AS (SELECT allocation_id,previous_allocation_id FROM allocations WHERE allocation_id=?
                UNION ALL SELECT a.allocation_id,a.previous_allocation_id FROM allocations a JOIN chain c ON c.previous_allocation_id=a.allocation_id)
                SELECT t.* FROM chain c JOIN deposit_transactions t USING(allocation_id) ORDER BY deposit_transaction_id
                """,a.id("allocation_id")));
        }
    }
    private void tickets()throws SQLException{
        var tickets=page("""
            SELECT c.*,u.full_name,b.bed_number,r.room_number,v.full_name responsible,
            IF(c.resolved_at>=NOW()-INTERVAL 7 DAY,1,0) eligible FROM complaints c JOIN users u ON c.resident_id=u.user_id
            JOIN allocations a USING(allocation_id) JOIN beds b ON b.bed_id=a.bed_id JOIN rooms r ON r.room_id=b.room_id
            LEFT JOIN users v ON v.user_id=c.assigned_to WHERE c.
            """.stripTrailing()+where+"""
             AND (?='' OR category=?) AND (?='' OR complaint_status=?) AND (?='' OR priority=?) AND (?='' OR room_number=?)
             ORDER BY complaint_status IN ('CLOSED','RESOLVED'),priority DESC,complaint_id DESC
            """,scope,category,category,state,state,f.get("priority"),f.get("priority"),room,room);
        for(var t:tickets)t.put("updates",d.list("SELECT x.*,u.full_name,CONVERT_TZ(x.created_at,'+00:00','+05:30') logged FROM complaint_updates x JOIN users u ON u.user_id=x.updated_by WHERE complaint_id=? ORDER BY update_id",t.id("complaint_id")));
        if(!resident)m.put("team",d.list("""
            SELECT u.user_id,u.full_name FROM users u WHERE u.account_status='ACTIVE' AND
            (u.user_id IN(SELECT owner_id FROM properties WHERE property_id=?) OR u.user_id IN(SELECT manager_id FROM property_managers WHERE property_id=? AND active=1))
            """,p,p));
    }
    private void menu()throws SQLException{
        LocalDate start=CommunityService.monday(f.get("day").isBlank()?today():f.date("day"));
        m.put("monday",start);m.put("sunday",start.plusDays(6));m.put("week",start.datesUntil(start.plusDays(7)).toList());
        m.put("previous",start.minusWeeks(1));m.put("next",start.plusWeeks(1));
        var items=d.list("""
            SELECT m.*,DAYNAME(menu_date) weekday_name,IF(TIMESTAMP(menu_date,serving_start_time)<=UTC_TIMESTAMP()+INTERVAL 330 MINUTE,1,0) served,
            (SELECT ROUND(AVG(rating),1) FROM food_feedback WHERE menu_id=m.menu_id) score,
            (SELECT rating FROM food_feedback WHERE menu_id=m.menu_id AND resident_id=?) mine
            FROM food_menus m WHERE property_id=? AND menu_date BETWEEN ? AND ?
            """+(resident?" AND publication_status='PUBLISHED'":"")+" ORDER BY menu_date,meal_type",user.id(),p,start,start.plusDays(6));
        if(!resident)for(var item:items)item.put("ratings",d.list("SELECT rating,comments FROM food_feedback WHERE menu_id=? ORDER BY feedback_id DESC LIMIT 10",item.id("menu_id")));
        m.put("items",items);
    }
    public byte[] image(String type,long id)throws SQLException{
        String sql=switch(type){
            case "expense" -> {if(!owner)throw new SecurityException();yield "expenses t WHERE t.expense_id=? AND t.property_id=?";}
            case "complaint" -> "complaints t WHERE t.complaint_id=? AND t."+where;
            case "payment" -> "payments t JOIN invoices i USING(invoice_id) WHERE t.payment_id=? AND i."+where;
            default -> throw new SecurityException();
        };
        var r=d.first("SELECT s.jpeg FROM "+sql.replace(" WHERE "," JOIN service_files s ON s.file_key=t.attachment_path WHERE "),id,scope);
        if(r==null)throw new SecurityException();
        return (byte[])r.get("jpeg");
    }
}
