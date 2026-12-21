package com.staymate.service;

import com.staymate.dao.StayDao;
import com.staymate.dao.StayDao.Row;
import com.staymate.util.Fields;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.*;
import java.util.UUID;
import static com.staymate.util.Fields.*;
import static com.staymate.service.Operations.*;

public final class BillingService {
    private final Operations x;
    private final StayDao d;
    private final Fields f;
    private final long uid,p;
    BillingService(Operations x){this.x=x;d=x.d;f=x.f;uid=x.uid;p=x.p;}
    public static final String METHODS="UPI,CASH,BANK_TRANSFER,CARD,OTHER";
    public static final String EXPENSES="ELECTRICITY,WATER,INTERNET,FOOD_AND_GROCERIES,STAFF_SALARIES,CLEANING,MAINTENANCE,PROPERTY_RENT,FURNITURE,REPAIRS,OTHER";
    public static String status(BigDecimal total,BigDecimal paid,boolean overdue){
        check(paid.signum()>=0 && total.compareTo(paid)>=0,"Payment exceeds the balance.");
        if(total.compareTo(paid)==0)return "PAID";
        if(overdue)return "OVERDUE";
        return paid.signum()>0?"PARTIALLY_PAID":"UNPAID";
    }
    private String method(){return f.one("method",METHODS.split(","));}
    private String reason(){return f.text("reason",500,true);}
    String run() throws SQLException {
        switch(x.op){
            case "pay" -> {pay();return "payments";}
            case "verify","rejectPayment","reverse" -> {permit(!x.resident);review();return "payments";}
            default -> permit(x.owner);
        }
        switch(x.op){
            case "generate" -> {
                var month=month(f.get("month"));
                check(!month.isAfter(YearMonth.from(today())),"Choose a month that has already started.");
                int count=generate(d,p,uid,month);
                x.result=count+" new invoices. Existing months were skipped. Overdue balances checked.";
            }
            case "adjust","cancelBill" -> adjust();
            case "deposit","refund" -> {deposit();return "deposits";}
            case "expense" -> {expense();return "expenses";}
            case "policy" -> {
                var start=x.time("start");var end=x.time("end");
                check(end.isAfter(start),"Closing time must follow opening time.");
                d.change("""
                    UPDATE property_settings SET visitor_start_time=?,visitor_end_time=?,grace_period_days=?,
                    late_fee_enabled=?,late_fee_amount=?,default_security_deposit=? WHERE property_id=?
                    """,start,end,f.number("grace",0,365),f.yes("enable"),f.amount("fee"),f.amount("defaultDeposit"),p);
                return "policy";
            }
        }
        return "rent";
    }
    public static YearMonth month(String input){
        try {
            var m=YearMonth.parse(input);
            check(m.getYear()>=1900 && m.getYear()<=2200,"Choose a valid month.");return m;
        } catch(DateTimeException e){throw new IllegalArgumentException("Check the billing month.");}
    }
    // Caller owns the property lock. Charge the bed occupied at the start of the month
    // or the first check-in thereafter, even if that resident later transferred.
    public static int generate(StayDao d,long p,long actor,YearMonth month) throws SQLException {
        return generate(d,p,actor,month,0);
    }
    // Checkout can precede the manual billing run. Only fill the departing resident's
    // current month and leave fees and other residents to the normal billing run.
    static void ensureCheckoutInvoice(StayDao d,long p,long actor,long resident) throws SQLException {
        generate(d,p,actor,YearMonth.from(today()),resident);
    }
    private static int generate(StayDao d,long p,long actor,YearMonth month,long departing) throws SQLException {
        var policy=d.require("SELECT * FROM property_settings WHERE property_id=?",p);
        var first=month.atDay(1);var last=month.atEndOfMonth();
        int count=0;
        for(var a:d.list("""
            SELECT a.* FROM allocations a WHERE a.property_id=? AND a.joining_date<=?
            AND (a.actual_checkout_date IS NULL OR a.actual_checkout_date>=?)
            AND (?=0 OR a.resident_id=?)
            AND NOT EXISTS(SELECT 1 FROM invoices i WHERE i.resident_id=a.resident_id AND i.property_id=a.property_id AND i.billing_month=?)
            ORDER BY a.resident_id,a.joining_date,a.allocation_id
            """,p,last,first,departing,departing,first)){
            long who=a.id("resident_id");
            if(d.first("SELECT invoice_id FROM invoices WHERE property_id=? AND resident_id=? AND billing_month=?",p,who,first)!=null)continue;
            var begin=LocalDate.parse(a.str("joining_date"));
            if(begin.isBefore(first))begin=first;
            var exit=d.first("SELECT actual_checkout_date FROM allocations WHERE property_id=? AND resident_id=? AND allocation_status='CHECKED_OUT' AND actual_checkout_date BETWEEN ? AND ? ORDER BY actual_checkout_date LIMIT 1",p,who,begin,last);
            var end=departing>0?today():(exit==null?last:LocalDate.parse(exit.str("actual_checkout_date")));
            var base=AccommodationService.prorate(a.money("agreed_monthly_rent"),end.getDayOfMonth()-begin.getDayOfMonth()+1,last.lengthOfMonth());
            var due=month.atDay(Math.min((int)policy.id("rent_due_day"),last.lengthOfMonth()));
            if(due.isBefore(begin))due=begin;
            long id=d.add("""
                INSERT INTO invoices(invoice_number,resident_id,property_id,allocation_id,billing_month,base_rent,due_date,invoice_status)
                VALUES(?,?,?,?,?,?,?,?)
                ""","SM-"+UUID.randomUUID(),who,p,a.id("allocation_id"),first,base,due,
                status(base,BigDecimal.ZERO,due.plusDays(policy.id("grace_period_days")).isBefore(today())));
            d.notifyUser(who,"INVOICE","Rent for "+month+" is ready. INR "+base+" due "+due,id);
            count++;
        }
        if(departing>0)return count;
        for(var i:d.list("""
            SELECT * FROM invoices WHERE property_id=? AND invoice_status NOT IN ('PAID','CANCELLED')
            AND DATE_ADD(due_date,INTERVAL ? DAY)<? FOR UPDATE
            """,p,policy.id("grace_period_days"),today())){
            var late=i.money("late_fee");
            if(Boolean.TRUE.equals(policy.get("late_fee_enabled")) && late.signum()==0
                    && i.money("paid_amount").signum()==0 && !pending(d,i.id("invoice_id"))){
                late=policy.money("late_fee_amount");
                if(late.signum()>0){
                    event(d,i,actor,"LATE_FEE","Fixed fee after grace period",i.money("total_amount").add(late));
                    d.notifyUser(i.id("resident_id"),"FEE","Late fee applied. INR "+late,i.id("invoice_id"));
                }
            }
            d.change("UPDATE invoices SET invoice_status='OVERDUE',late_fee=? WHERE invoice_id=?",late,i.id("invoice_id"));
        }
        return count;
    }
    private static void event(StayDao d,Row i,long actor,String type,String why,BigDecimal after)throws SQLException{
        d.change("INSERT INTO billing_events(invoice_id,actor,event_type,explanation,before_amount,after_amount) VALUES(?,?,?,?,?,?)",
            i.id("invoice_id"),actor,type,why,i.money("total_amount"),after);
    }
    private static boolean pending(StayDao d,long id)throws SQLException{
        return d.first("SELECT payment_id FROM payments WHERE invoice_id=? AND verification_status='PENDING_VERIFICATION'",id)!=null;
    }
    private Row invoice(long id)throws SQLException{
        var i=d.require("SELECT * FROM invoices WHERE invoice_id=? AND "+(x.resident?"resident_id":"property_id")+"=? FOR UPDATE",id,x.resident?uid:p);
        check(!"CANCELLED".equals(i.str("invoice_status")),"Invoice cancelled.");
        x.p=i.id("property_id");return i;
    }
    private void adjust()throws SQLException{
        long id=x.id();var i=invoice(id);
        check(i.money("paid_amount").signum()==0 && !pending(d,id) && d.first("SELECT payment_id FROM payments WHERE invoice_id=? AND receipt_number IS NOT NULL",id)==null,
            "An invoice with payment history is locked. Review pending payments first.");
        if(x.op.equals("cancelBill")){
            event(d,i,uid,"CANCELLED",reason(),BigDecimal.ZERO);
            d.change("UPDATE invoices SET invoice_status='CANCELLED' WHERE invoice_id=?",id);
        } else {
            var power=f.amount("electricity");var water=f.amount("water");var food=f.amount("food");var other=f.amount("other");var discount=f.amount("discount");
            var total=i.money("base_rent").add(i.money("late_fee")).add(power).add(water).add(food).add(other).subtract(discount);
            check(total.signum()>=0,"Discount exceeds the invoice.");
            event(d,i,uid,"ADJUSTMENT",reason(),total);
            d.change("UPDATE invoices SET electricity_charge=?,water_charge=?,food_charge=?,other_charges=?,discount=?,invoice_status=? WHERE invoice_id=?",
                power,water,food,other,discount,status(total,BigDecimal.ZERO,"OVERDUE".equals(i.str("invoice_status"))),id);
        }
        d.notifyUser(i.id("resident_id"),"INVOICE","Invoice updated. Review your rent statement.",id);
    }
    private void pay()throws SQLException{
        long id=x.id();var i=invoice(id);var amount=x.positive();String method=method();
        var ref=f.text("reference",120,x.resident || !method.equals("CASH"));
        var date=x.past("date");
        BigDecimal waiting=d.require("SELECT COALESCE(SUM(amount),0.00) waiting FROM payments WHERE invoice_id=? AND verification_status='PENDING_VERIFICATION'",id).money("waiting");
        check(waiting.add(amount).compareTo(i.money("outstanding_amount"))<=0,"This amount exceeds the balance after pending payments.");
        if(ref!=null)check(d.first("SELECT payment_id FROM payments WHERE invoice_id=? AND transaction_reference=? AND verification_status IN ('VERIFIED','PENDING_VERIFICATION')",id,ref)==null,"That payment reference has already been submitted.");
        long payment=d.add("""
            INSERT INTO payments(invoice_id,resident_id,amount,payment_method,transaction_reference,payment_date,attachment_path,idempotency_key)
            VALUES(?,?,?,?,?,?,?,?)
            """,id,i.id("resident_id"),amount,method,ref,date,x.file(),uid+"-"+f.get("submission"));
        x.target=payment;
        if(!x.resident && f.yes("received")) verify(i,payment,amount);
        else x.result="Payment submitted for verification. Your balance changes only after verification.";
    }
    private void review()throws SQLException{
        long id=x.id();
        Row payment=d.require("SELECT t.* FROM payments t JOIN invoices i USING(invoice_id) WHERE payment_id=? AND i.property_id=? FOR UPDATE",id,p);
        var i=invoice(payment.id("invoice_id"));
        if(x.op.equals("reverse")){
            permit(x.owner);
            changed(d.change("UPDATE payments SET verification_status='REVERSED',rejection_reason=? WHERE payment_id=? AND verification_status='VERIFIED'",reason(),id));
            update(i,payment.money("amount").negate());
            d.notifyUser(i.id("resident_id"),"PAYMENT","Payment reversed. See payment history for details.",id);
            return;
        }
        check(payment.str("verification_status").equals("PENDING_VERIFICATION"),"Already reviewed.");
        if(x.op.equals("verify")){
            check(f.yes("received"),"Verify receipt of funds first.");
            verify(i,id,payment.money("amount"));
        } else {
            d.change("UPDATE payments SET verification_status='REJECTED',rejection_reason=?,verified_by=?,verified_at=NOW() WHERE payment_id=?",reason(),uid,id);
            d.notifyUser(i.id("resident_id"),"PAYMENT","Payment rejected. See payment history for the reason.",id);
        }
    }
    private void verify(Row i,long id,BigDecimal amount)throws SQLException{
        update(i,amount);
        changed(d.change("UPDATE payments SET verification_status='VERIFIED',verified_by=?,verified_at=NOW(),receipt_number=? WHERE payment_id=? AND verification_status='PENDING_VERIFICATION'",
            uid,"RC-"+UUID.randomUUID(),id));
        d.notifyUser(i.id("resident_id"),"PAYMENT","INR "+amount+" verified. Your receipt is ready.",id);
        x.result="Payment verified and receipt issued.";
    }
    private void update(Row i,BigDecimal delta)throws SQLException{
        var paid=i.money("paid_amount").add(delta);
        var grace=d.require("SELECT grace_period_days FROM property_settings WHERE property_id=?",p).id("grace_period_days");
        var late=LocalDate.parse(i.str("due_date")).plusDays(grace).isBefore(today());
        d.change("UPDATE invoices SET paid_amount=?,invoice_status=? WHERE invoice_id=?",paid,status(i.money("total_amount"),paid,late),i.id("invoice_id"));
    }
    private void deposit()throws SQLException{
        long id=x.id();var amount=x.positive();boolean refund=x.op.equals("refund");
        Row a=d.require("SELECT * FROM allocations WHERE allocation_id=? AND property_id=? FOR UPDATE",id,p);
        var held=new AccommodationService(d).held(id);
        if(refund){
            check(amount.compareTo(held)<=0,"Amount exceeds the deposit held.");
            changed(d.change("""
                UPDATE checkout_settlements s JOIN checkout_requests q USING(checkout_request_id)
                SET s.refunded=s.refunded+? WHERE q.allocation_id=? AND q.request_status='COMPLETED' AND s.refund_due>=?
                """,amount,id,amount));
        } else check(a.get("active_bed")!=null && held.add(amount).compareTo(a.money("agreed_security_deposit"))<=0,"Exceeds the agreed deposit or stay already ended.");
        d.change("INSERT INTO deposit_transactions(allocation_id,resident_id,transaction_type,amount,transaction_date,transaction_reference,recorded_by,reason) VALUES(?,?,?,?,?,?,?,?)",
            id,a.id("resident_id"),refund?"REFUND":"RECEIPT",amount,today(),f.text("reference",120,true),uid,reason());
        d.notifyUser(a.id("resident_id"),"DEPOSIT","Deposit "+(refund?"refund":"receipt")+" recorded. INR "+amount,id);
    }
    private void expense()throws SQLException{
        long id=f.get("id").isEmpty()?0:x.id();
        if(id>0)d.require("SELECT expense_id FROM expenses WHERE expense_id=? AND property_id=? FOR UPDATE",id,p);
        String set="category=?,description=?,amount=?,expense_date=?,vendor_name=?,payment_method=?,transaction_reference=?,attachment_path=COALESCE(?,"+(id>0?"attachment_path":"NULL")+"),recorded_by=?,property_id=?";
        Object[] data={f.one("category",EXPENSES.split(",")),f.text("description",1000,true),x.positive(),x.past("date"),f.text("vendor",150,false),method(),f.text("reference",120,false),x.file(),uid,p};
        if(id==0)x.target=d.add("INSERT INTO expenses SET "+set,data);
        else {
            var args=java.util.Arrays.copyOf(data,12);args[10]=id;args[11]=p;
            d.change("UPDATE expenses SET "+set+" WHERE expense_id=? AND property_id=?",args);
        }
    }
}
