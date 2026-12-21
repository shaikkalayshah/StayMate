package com.staymate.service;

import com.staymate.dao.StayDao;
import com.staymate.dao.StayDao.Row;
import com.staymate.util.Fields;
import java.sql.SQLException;
import java.time.LocalDate;
import java.math.*;
import java.util.UUID;
import static com.staymate.util.Fields.*;

public final class AccommodationService {
    private final StayDao d;
    public AccommodationService(StayDao dao) { d=dao; }

    public void expire() throws SQLException {
        for(Row r:d.list("""
            SELECT request_id,resident_id,reserved_bed_id FROM accommodation_requests
            WHERE request_status='APPROVED' AND reservation_expires_at<=NOW() FOR UPDATE
            """)) {
            bed(r.id("reserved_bed_id"),"RESERVED","AVAILABLE");
            d.change("UPDATE accommodation_requests SET request_status='EXPIRED' WHERE request_id=?",r.id("request_id"));
            d.notifyUser(r.id("resident_id"),"EXPIRY","Your bed reservation expired.",r.id("request_id"));
        }
    }
    private void bed(long id,String before,String after) throws SQLException {
        check(d.change("UPDATE beds SET bed_status=? WHERE bed_id=? AND bed_status=?",after,id,before)==1,
            "Bed availability changed. Refresh and select another bed.");
    }
    private void lockResident(long uid) throws SQLException {
        d.require("SELECT user_id FROM users WHERE user_id=? AND role='RESIDENT' AND account_status='ACTIVE' FOR UPDATE",uid);
        check(d.first("SELECT allocation_id FROM allocations WHERE active_resident=?",uid)==null,"Resident already has a bed.");
    }
    private Row available(long p,long bed) throws SQLException {
        return d.require("""
            SELECT b.bed_id,r.monthly_rent,r.security_deposit FROM beds b JOIN rooms r ON r.room_id=b.room_id
            WHERE b.property_id=? AND b.bed_id=? AND b.bed_status='AVAILABLE' AND r.room_status='ACTIVE' FOR UPDATE
            """,p,bed);
    }
    public void apply(long uid,Fields f) throws SQLException {
        long p=f.id("listing");
        d.require("SELECT property_id FROM properties WHERE property_id=? AND property_status='ACTIVE' AND publication_status='PUBLISHED' FOR UPDATE",p);
        lockResident(uid);
        check(d.count("SELECT COUNT(*) n FROM accommodation_requests WHERE pending_for=?",uid)<5,"You already have five pending requests.");
        check(d.first("SELECT request_id FROM accommodation_requests WHERE resident_id=? AND property_id=? AND request_status IN ('PENDING','APPROVED') LIMIT 1",uid,p)==null,
            "You already have a request at this property.");
        var min=f.amount("minRent");
        var max=f.amount("maxRent");
        check(max.compareTo(min)>=0,"Check your rent range.");
        var arrival=f.date("arrival");
        check(!arrival.isBefore(today()),"Choose today or a future arrival date.");
        int sharing=f.number("sharing",1,6);
        check(d.first("SELECT room_id FROM rooms WHERE property_id=? AND capacity=? AND room_status='ACTIVE' LIMIT 1",p,sharing)!=null,
            "This sharing type is no longer listed.");
        d.change("""
            INSERT INTO accommodation_requests(resident_id,property_id,preferred_sharing_type,expected_check_in_date,
              expected_duration,minimum_rent,maximum_rent,message) VALUES(?,?,?,?,?,?,?,?)
            """,uid,p,sharing,arrival,f.text("duration",80,true),min,max,f.text("message",1000,false));
    }

    public void cancel(long uid,long request) throws SQLException {
        Row r=d.require("SELECT * FROM accommodation_requests WHERE resident_id=? AND request_id=? AND request_status IN ('PENDING','APPROVED') FOR UPDATE",uid,request);
        if(r.str("request_status").equals("APPROVED")) bed(r.id("reserved_bed_id"),"RESERVED","AVAILABLE");
        d.change("UPDATE accommodation_requests SET request_status='CANCELLED' WHERE request_id=?",request);
    }

    public void decide(long p,long actor,Fields f,boolean approve) throws SQLException {
        long request=f.id("request");
        Row r=d.require("SELECT resident_id FROM accommodation_requests WHERE property_id=? AND request_id=? AND request_status='PENDING' FOR UPDATE",p,request);
        long uid=r.id("resident_id");
        if(!approve) {
            String why=f.text("reason",500,true);
            d.change("UPDATE accommodation_requests SET request_status='REJECTED',decision_reason=?,reviewed_by=? WHERE request_id=?",why,actor,request);
            d.notifyUser(uid,"REQUEST","Request declined. "+why,request);
            return;
        }
        lockResident(uid);
        check(d.first("SELECT request_id FROM accommodation_requests WHERE resident_id=? AND request_status='APPROVED' LIMIT 1",uid)==null,
            "This resident already holds a reservation.");
        long target=f.id("bed");
        available(p,target);
        bed(target,"AVAILABLE","RESERVED");
        d.change("""
            UPDATE accommodation_requests a JOIN property_settings s ON s.property_id=a.property_id
            SET a.request_status='APPROVED',a.reserved_bed_id=?,a.reviewed_by=?,
            a.reservation_expires_at=DATE_ADD(NOW(),INTERVAL s.reservation_expiry_hours HOUR) WHERE a.request_id=?
            """,target,actor,request);
        d.notifyUser(uid,"RESERVATION","Request approved. Check your reservation deadline.",request);
    }

    public static BigDecimal prorate(BigDecimal rent,int days,int monthDays) {
        check(days>=0 && days<=monthDays && monthDays>0 && rent.signum()>=0,"Invalid billing period.");
        return rent.multiply(BigDecimal.valueOf(days)).divide(BigDecimal.valueOf(monthDays),2,RoundingMode.HALF_UP);
    }

    public void checkIn(long p,long actor,Fields f) throws SQLException {
        long request=f.id("request");
        Row r=d.require("""
            SELECT a.resident_id,a.reserved_bed_id,s.default_notice_period_days,s.rent_due_day
            FROM accommodation_requests a JOIN property_settings s USING(property_id)
            WHERE a.property_id=? AND a.request_id=? AND a.request_status='APPROVED' AND a.reservation_expires_at>NOW() FOR UPDATE
            """,p,request);
        long uid=r.id("resident_id"),target=r.id("reserved_bed_id");
        lockResident(uid);
        LocalDate date=f.date("joining");
        check(date.equals(today()),"Check in on the actual day of arrival.");
        LocalDate expected=f.get("expected").isEmpty()?null:f.date("expected");
        check(expected==null || !expected.isBefore(date),"Departure cannot precede arrival.");
        BigDecimal rent=f.amount("rent"),deposit=f.amount("deposit"),received=f.amount("received");
        check(received.compareTo(deposit)<=0,"Received deposit exceeds the agreement.");
        check(f.yes("verified"),"Confirm the resident identity before check-in.");
        d.change("""
            INSERT INTO resident_profiles(user_id,verification_status) VALUES(?,'VERIFIED')
            ON DUPLICATE KEY UPDATE verification_status='VERIFIED'
            """,uid);
        bed(target,"RESERVED","OCCUPIED");
        long allocation=d.add("""
            INSERT INTO allocations(resident_id,property_id,bed_id,agreed_monthly_rent,agreed_security_deposit,joining_date,notice_period_days,created_by,expected_checkout_date)
            VALUES(?,?,?,?,?,?,?,?,?)
            """,uid,p,target,rent,deposit,date,r.id("default_notice_period_days"),actor,expected);
        if(received.signum()>0) deposit(allocation,uid,actor,"RECEIPT",received,"Check-in",null);
        d.change("UPDATE accommodation_requests SET request_status='COMPLETED' WHERE request_id=?",request);
        d.change("UPDATE accommodation_requests SET request_status='CANCELLED',decision_reason='Checked in elsewhere' WHERE resident_id=? AND request_status='PENDING'",uid);
        LocalDate month=date.withDayOfMonth(1);
        BigDecimal base=prorate(rent,date.lengthOfMonth()-date.getDayOfMonth()+1,date.lengthOfMonth());
        LocalDate due=month.withDayOfMonth(Math.min(month.lengthOfMonth(),(int)r.id("rent_due_day")));
        check(d.first("SELECT invoice_id FROM invoices WHERE resident_id=? AND property_id=? AND billing_month=?",uid,p,month)==null,
            "An invoice already exists for this month. Resolve same-month readmission before check-in.");
        long invoice=d.add("""
            INSERT INTO invoices(invoice_number,resident_id,property_id,allocation_id,billing_month,base_rent,due_date,invoice_status)
            VALUES(?,?,?,?,?,?,?,?)
            ""","SM-"+UUID.randomUUID(),uid,p,allocation,month,base,due.isBefore(date)?date:due,base.signum()==0?"PAID":"UNPAID");
        d.notifyUser(uid,"INVOICE","Checked in. Initial rent invoice generated for INR "+base,invoice);
    }

    private void deposit(long a,long uid,long actor,String type,BigDecimal amount,String reason,String ref) throws SQLException {
        d.change("""
            INSERT INTO deposit_transactions(allocation_id,resident_id,transaction_type,amount,reason,transaction_reference,transaction_date,recorded_by)
            VALUES(?,?,?,?,?,?,?,?)
            """,a,uid,type,amount,reason,ref,today(),actor);
    }

    public void transfer(long p,long actor,Fields f) throws SQLException {
        long id=f.id("allocation"),target=f.id("bed");
        Row old=d.require("SELECT * FROM allocations WHERE allocation_id=? AND property_id=? AND allocation_status='ACTIVE' FOR UPDATE",id,p);
        available(p,target);
        bed(target,"AVAILABLE","OCCUPIED");
        bed(old.id("bed_id"),"OCCUPIED","AVAILABLE");
        d.change("UPDATE allocations SET allocation_status='TRANSFERRED',actual_checkout_date=? WHERE allocation_id=?",today(),id);
        long next=d.add("""
            INSERT INTO allocations(resident_id,property_id,bed_id,agreed_monthly_rent,agreed_security_deposit,joining_date,notice_period_days,created_by,previous_allocation_id,expected_checkout_date)
            VALUES(?,?,?,?,?,?,?,?,?,?)
            """,old.id("resident_id"),p,target,f.amount("rent"),old.money("agreed_security_deposit"),today(),
            old.id("notice_period_days"),actor,id,old.get("expected_checkout_date"));
        d.notifyUser(old.id("resident_id"),"TRANSFER","Your room transfer is complete.",next);
    }

    public void leave(long uid,Fields f) throws SQLException {
        Row a=d.require("SELECT allocation_id,notice_period_days FROM allocations WHERE active_resident=? AND allocation_status='ACTIVE' FOR UPDATE",uid);
        LocalDate date=f.date("departure");
        check(!date.isBefore(today()),"Choose today or a future date.");
        d.change("""
            INSERT INTO checkout_requests(allocation_id,resident_id,requested_checkout_date,reason,notice_period_status)
            VALUES(?,?,?,?,?)
            """,a.id("allocation_id"),uid,date,f.text("reason",500,true),date.isBefore(today().plusDays(a.id("notice_period_days")))?"SHORT":"MET");
        d.change("UPDATE allocations SET allocation_status='NOTICE_PERIOD' WHERE allocation_id=?",a.id("allocation_id"));
    }

    // Follow this tenancy through transfers without mixing deposits from earlier stays.
    public BigDecimal held(long allocation) throws SQLException {
        return d.require("""
            WITH RECURSIVE chain AS (
              SELECT allocation_id,previous_allocation_id FROM allocations WHERE allocation_id=?
              UNION ALL SELECT a.allocation_id,a.previous_allocation_id FROM allocations a JOIN chain c ON c.previous_allocation_id=a.allocation_id)
            SELECT COALESCE(SUM(CASE WHEN t.transaction_type='RECEIPT' THEN t.amount ELSE -t.amount END),0.00) held
            FROM chain c JOIN deposit_transactions t USING(allocation_id)
            LEFT JOIN deposit_transactions v ON v.reversal_of=t.deposit_transaction_id
            WHERE t.transaction_type<>'REVERSAL' AND v.deposit_transaction_id IS NULL
            """,allocation).money("held");
    }

    public void finish(long p,long actor,Fields f,boolean reject,boolean owner) throws SQLException {
        long request=f.id("checkout");
        Row a=d.require("""
            SELECT a.*,q.requested_checkout_date,q.notice_period_status FROM allocations a JOIN checkout_requests q USING(allocation_id)
            WHERE q.checkout_request_id=? AND a.property_id=? AND a.allocation_status='NOTICE_PERIOD' AND q.request_status='PENDING' FOR UPDATE
            """,request,p);
        long uid=a.id("resident_id"),id=a.id("allocation_id");
        if(reject) {
            d.change("UPDATE checkout_requests SET request_status='REJECTED',reviewed_by=?,decision_reason=? WHERE checkout_request_id=?",actor,f.text("reason",500,true),request);
            d.change("UPDATE allocations SET allocation_status='ACTIVE' WHERE allocation_id=?",id);
            d.notifyUser(uid,"CHECKOUT","Check-out declined. See the decision in your dashboard.",request);
            return;
        }
        LocalDate now=today();
        check(!LocalDate.parse(a.str("requested_checkout_date")).isAfter(now),"Wait until the requested date to release this bed.");
        check(!a.str("notice_period_status").equals("SHORT") || f.yes("waive"),"Confirm the short notice waiver.");
        BigDecimal held=held(id),deduct=f.amount("deduction"),refund=f.amount("refund");
        check(deduct.add(refund).compareTo(held)<=0,"Settlement exceeds the held deposit.");
        check(owner || deduct.signum()==0,"Only the owner may approve deductions.");
        String notes=f.text("reason",500,true);
        if(deduct.signum()>0) deposit(id,uid,actor,"DEDUCTION",deduct,notes,null);
        if(refund.signum()>0) deposit(id,uid,actor,"REFUND",refund,notes,f.text("reference",120,true));
        BillingService.ensureCheckoutInvoice(d,p,actor,uid);
        Row inv=d.first("""
            SELECT i.*,a.joining_date,a.agreed_monthly_rent FROM invoices i JOIN allocations a USING(allocation_id)
            WHERE i.resident_id=? AND i.property_id=? AND i.billing_month=? AND i.invoice_status<>'CANCELLED' FOR UPDATE
            """,uid,p,now.withDayOfMonth(1));
        check(d.first("SELECT payment_id FROM payments t JOIN invoices i USING(invoice_id) WHERE i.resident_id=? AND i.property_id=? AND t.verification_status='PENDING_VERIFICATION' LIMIT 1",uid,p)==null,"Review pending payments before checkout.");
        BigDecimal credit=BigDecimal.ZERO;
        if(inv!=null) {
            LocalDate start=LocalDate.parse(inv.str("joining_date"));
            int first=start.isBefore(now.withDayOfMonth(1))?1:start.getDayOfMonth();
            BigDecimal base=prorate(inv.money("agreed_monthly_rent"),now.getDayOfMonth()-first+1,now.lengthOfMonth());
            if(inv.money("base_rent").compareTo(base)>0) {
                BigDecimal delta=inv.money("base_rent").subtract(base).min(inv.money("total_amount"));
                // Offset unpaid rent first. Keep verified payments intact and disclose
                // only the excess already paid as a separate credit in the settlement.
                BigDecimal adjustment=delta.min(inv.money("outstanding_amount"));
                credit=delta.subtract(adjustment);
                if(adjustment.signum()>0) {
                    d.change("UPDATE invoices SET base_rent=base_rent-?,invoice_status=? WHERE invoice_id=?",adjustment,
                        inv.money("outstanding_amount").compareTo(adjustment)==0?"PAID":inv.str("invoice_status"),inv.id("invoice_id"));
                }
            }
        }
        BigDecimal rentDue=d.require("SELECT COALESCE(SUM(outstanding_amount),0.00) balance FROM invoices WHERE resident_id=? AND property_id=? AND invoice_status<>'CANCELLED'",uid,p).money("balance");
        d.change("INSERT INTO checkout_settlements(checkout_request_id,held,deduction,refunded,rent_due,rent_credit,notes) VALUES(?,?,?,?,?,?,?)",request,held,deduct,refund,rentDue,credit,notes);
        d.change("UPDATE allocations SET allocation_status='CHECKED_OUT',actual_checkout_date=? WHERE allocation_id=?",now,id);
        bed(a.id("bed_id"),"OCCUPIED","AVAILABLE");
        d.change("UPDATE visitors SET visitor_status='CANCELLED' WHERE resident_id=? AND property_id=? AND visitor_status IN ('REQUESTED','APPROVED')",uid,p);
        d.change("UPDATE leave_requests l JOIN allocations al USING(allocation_id) SET l.leave_status='CANCELLED' WHERE al.property_id=? AND l.resident_id=? AND l.leave_status IN ('PENDING','APPROVED')",p,uid);
        d.change("""
            UPDATE checkout_requests SET request_status='COMPLETED',reviewed_by=?,decision_reason=?,completed_at=NOW(),
            notice_period_status=IF(notice_period_status='SHORT','WAIVED',notice_period_status) WHERE checkout_request_id=?
            """,actor,notes,request);
        d.notifyUser(uid,"CHECKOUT","Check-out complete. Deposit refund outstanding INR "+held.subtract(deduct).subtract(refund),request);
    }
}
