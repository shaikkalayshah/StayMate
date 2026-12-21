package com.staymate.dao;

import com.staymate.dao.StayDao.Row;
import com.staymate.model.User;
import com.staymate.service.ReportPeriod;
import com.staymate.util.Fields;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.math.BigDecimal;
import java.sql.SQLException;

/** Dashboard reads use the same authenticated property as the front desk. */
public final class AnalyticsDao {
    private final StayDao db;
    private final long pid;
    private final User actor;

    public AnalyticsDao(StayDao db, User actor, long pid) throws SQLException {
        this.db=db; this.actor=actor; this.pid=pid;
        if(pid<=0)throw new SecurityException();
        String access=switch(actor.role()){
            case "OWNER" -> "p.owner_id=?";
            case "MANAGER" -> "EXISTS (SELECT 1 FROM property_managers g WHERE g.property_id=p.property_id AND g.manager_id=? AND g.active=1)";
            default -> throw new SecurityException();
        };
        if(db.first("SELECT p.property_id FROM properties p WHERE p.property_id=? AND p.property_status='ACTIVE' AND "+access,pid,actor.id())==null)
            throw new SecurityException();
    }

    public void dashboard(Map<String,Object> m,ReportPeriod period,boolean custom) throws SQLException {
        m.put("from",period.start());m.put("to",period.end());m.put("customRange",custom);
        m.put("queue",db.require("""
            SELECT (SELECT COUNT(*) FROM visitors WHERE property_id=? AND visitor_status='REQUESTED') visitors,
             (SELECT COUNT(*) FROM visitors WHERE property_id=? AND visitor_status='CHECKED_IN') inside,
             (SELECT COUNT(*) FROM leave_requests l JOIN allocations a USING(allocation_id)
                 WHERE a.property_id=? AND l.leave_status='PENDING') leavesWaiting,
             (SELECT COUNT(*) FROM allocations WHERE property_id=? AND active_bed IS NOT NULL) activeCount,
             (SELECT COUNT(*) FROM accommodation_requests WHERE property_id=? AND request_status='APPROVED') arrivals,
             (SELECT COUNT(*) FROM complaints WHERE property_id=? AND priority='URGENT' AND complaint_status NOT IN ('RESOLVED','CLOSED')) urgent
            """,pid,pid,pid,pid,pid,pid));
        m.put("recentRequests",db.list("""
            SELECT u.full_name label,a.request_status detail, a.expected_check_in_date stamp
            FROM accommodation_requests a JOIN users u ON u.user_id=a.resident_id WHERE a.property_id=?
            ORDER BY a.created_at DESC,a.request_id DESC LIMIT 4
            """,pid));
        m.put("recentIssues",db.list("""
            SELECT title label,complaint_status detail,priority stamp FROM complaints
            WHERE property_id=? ORDER BY created_at DESC,complaint_id DESC LIMIT 4
            """,pid));
        m.put("issueMix",db.list("SELECT complaint_status label, COUNT(*) n FROM complaints WHERE property_id=? GROUP BY complaint_status ORDER BY complaint_status",pid));
        if(!actor.role().equals("OWNER"))return;
        m.put("cash",cash(period));
        m.put("recentPayments",db.list("""
            SELECT u.full_name label,t.amount amount,t.payment_date stamp,t.payment_id
            FROM payments t JOIN invoices i USING(invoice_id) JOIN users u ON u.user_id=t.resident_id
            WHERE i.property_id=? AND t.verification_status='VERIFIED' AND t.payment_date BETWEEN ? AND ?
            ORDER BY t.payment_date DESC,t.payment_id DESC LIMIT 4
            """,pid,period.start(),period.end()));
        ReportPeriod trend=custom?period:new ReportPeriod(period.start().minusMonths(5),period.end());
        m.put("series",months(trend));
    }

    public Row cash(ReportPeriod period)throws SQLException{
        requireOwner();
        Row r=db.require("""
            SELECT (SELECT COALESCE(SUM(t.amount),0.00) FROM payments t JOIN invoices i ON i.invoice_id=t.invoice_id
             WHERE i.property_id=? AND t.verification_status='VERIFIED' AND t.payment_date BETWEEN ? AND ?) income,
             (SELECT COALESCE(SUM(amount),0.00) FROM expenses WHERE property_id=? AND expense_date BETWEEN ? AND ?) spending
            """,pid,period.start(),period.end(),pid,period.start(),period.end());
        r.put("net",r.money("income").subtract(r.money("spending")));
        return r;
    }

    public void requireOwner(){ if(!actor.role().equals("OWNER"))throw new SecurityException(); }

    /** Each side is aggregated first, so two payments and three bills never multiply one another. */
    public List<Row> months(ReportPeriod period) throws SQLException {
        requireOwner();
        List<Row> actual=db.list("""
            SELECT DATE_FORMAT(day_paid,'%Y-%m') ym,SUM(received) income,SUM(spent) spending FROM (
              SELECT t.payment_date day_paid,t.amount received,0.00 spent FROM payments t JOIN invoices i USING(invoice_id)
              WHERE i.property_id=? AND t.verification_status='VERIFIED' AND t.payment_date BETWEEN ? AND ?
              UNION ALL SELECT expense_date,0.00,amount FROM expenses WHERE property_id=? AND expense_date BETWEEN ? AND ?
            ) x GROUP BY ym ORDER BY ym
            """,pid,period.start(),period.end(),pid,period.start(),period.end());
        Map<String,Row> indexed=new HashMap<>();
        for(Row r:actual)indexed.put(r.str("ym"),r);
        var result=new ArrayList<Row>();
        for(YearMonth ym=YearMonth.from(period.start()); !ym.isAfter(YearMonth.from(period.end())); ym=ym.plusMonths(1)){
            Row row=indexed.getOrDefault(ym.toString(),new Row());
            row.put("label",ym.format(DateTimeFormatter.ofPattern("MMM yy",Locale.ENGLISH)));
            row.putIfAbsent("income",BigDecimal.ZERO.setScale(2));row.putIfAbsent("spending",BigDecimal.ZERO.setScale(2));
            row.put("net",row.money("income").subtract(row.money("spending")));
            result.add(row);
        }
        return result;
    }

    public List<Row> portfolioCosts(ReportPeriod period)throws SQLException{
        requireOwner();
        return db.list("""
            SELECT p.property_name label,COALESCE(SUM(e.amount),0.00) total FROM properties p
            LEFT JOIN expenses e ON e.property_id=p.property_id AND e.expense_date BETWEEN ? AND ?
            WHERE p.owner_id=? AND p.property_status='ACTIVE' GROUP BY p.property_id ORDER BY total DESC,p.property_id LIMIT 100
            """,period.start(),period.end(),actor.id());
    }
}
