package com.staymate.dao;

import com.staymate.dao.StayDao.Row;
import com.staymate.model.User;
import com.staymate.service.ReportPeriod;
import com.staymate.util.Fields;
import com.staymate.util.Report;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** A report's page and its full CSV use exactly the same projection, scope and ordering. */
public final class OwnerReports {
    public static final int PAGE_SIZE=20;
    private final StayDao db;
    private final AnalyticsDao analytics;
    private final long pid;
    private final ReportPeriod dates;
    private final String type;
    private final Map<String,Object> metrics=new LinkedHashMap<>();
    private final Map<String,Object> extras=new HashMap<>();
    private record Detail(String caption,String explanation,List<String> headers,String query,Object[] args) {
        Detail(String caption,String explanation,String names,String query,Object... args){
            this(caption,explanation,List.of(names.split(",")),query,args);
        }
    }
    private final Detail detail;

    public OwnerReports(StayDao db,User user,long property,Fields f)throws SQLException {
        if(!"OWNER".equals(user.role()))throw new SecurityException();
        this.db=db;pid=property;
        analytics=new AnalyticsDao(db,user,property);
        type=f.get("report").isEmpty()?"occupancy":f.one("report","occupancy","rent","expenses","cash","residents","complaints");
        dates=ReportPeriod.read(f);
        detail=switch(type){
            case "rent" -> rent();
            case "expenses" -> expenses();
            case "cash" -> cash();
            case "residents" -> residents();
            case "complaints" -> complaints();
            default -> occupancy();
        };
    }

    public void load(Map<String,Object> m,Fields f)throws SQLException{
        int page=f.get("page").isEmpty()?1:f.number("page",1,100000);
        List<Row> rows=db.list(detail.query()+" LIMIT "+(PAGE_SIZE+1)+" OFFSET "+((page-1)*PAGE_SIZE),detail.args());
        m.put("moreRows",rows.size()>PAGE_SIZE);
        if(rows.size()>PAGE_SIZE)rows.remove(PAGE_SIZE);
        m.put("reportPage",page);m.put("reportRows",rows);m.put("reportColumns",detail.headers());
        m.put("report",type);m.put("caption",detail.caption());m.put("explainReport",detail.explanation());
        m.put("from",dates.start());m.put("to",dates.end());m.put("totals",metrics);
        if(Set.of("cash","expenses","rent").contains(type))m.put("series",analytics.months(dates));
        m.putAll(extras);
    }

    public void export(PrintWriter out,String propertyName)throws SQLException {
        String range=type.equals("occupancy")?"Live on "+Fields.today():dates.start()+" to "+dates.end();
        out.print("\ufeffProperty,Period,"+String.join(",",detail.headers())+"\r\n");
        String prefix=Report.cell(propertyName)+","+Report.cell(range)+",";
        db.stream(detail.query(),row->out.print(prefix+row.values().stream()
                .map(v->v instanceof Number?v.toString():Report.cell(v)).collect(Collectors.joining(","))+"\r\n"),detail.args());
    }
    public String filename(){return "StayMate-"+type+"-"+pid+".csv";}

    private void amount(String label,BigDecimal value){metrics.put(label,"₹"+value.setScale(2).toPlainString());}
    private Detail occupancy()throws SQLException{
        String where=" FROM rooms r LEFT JOIN beds b ON b.room_id=r.room_id WHERE r.property_id=? AND r.room_status<>'ARCHIVED' ";
        String counts="""
            COUNT(b.bed_id) beds,COALESCE(SUM(b.bed_status='OCCUPIED'),0) occupied,
            COALESCE(SUM(b.bed_status='AVAILABLE'),0) available,COALESCE(SUM(b.bed_status='RESERVED'),0) reserved,
            COALESCE(SUM(b.bed_status='MAINTENANCE'),0) maintenance
            """;
        var r=db.require("SELECT "+counts+where,pid);
        metrics.put("Total beds",r.get("beds"));metrics.put("Occupied",r.get("occupied"));
        metrics.put("Available",r.get("available"));metrics.put("Reserved",r.get("reserved"));
        metrics.put("Maintenance",r.get("maintenance"));
        metrics.put("Occupancy",ReportPeriod.percent(BigDecimal.valueOf(r.id("occupied")),BigDecimal.valueOf(r.id("beds")))+"%");
        return new Detail("Rooms and beds","Live bed status for the selected property. Archived rooms are excluded.",
            "Floor,Room,Beds,Occupied,Available,Reserved,Maintenance,Occupancy (%)",
            "SELECT r.floor_number,r.room_number,"+counts+",COALESCE(ROUND(100*SUM(b.bed_status='OCCUPIED')/NULLIF(COUNT(b.bed_id),0),1),0) pct"
                +where+" GROUP BY r.room_id ORDER BY r.floor_number,r.room_number,r.room_id",pid);
    }

    private Detail rent()throws SQLException{
        String where=" FROM invoices i JOIN users u ON i.resident_id=u.user_id WHERE i.property_id=? AND i.invoice_status<>'CANCELLED' AND i.billing_month BETWEEN ? AND ? ";
        var first=dates.start().withDayOfMonth(1);
        var r=db.require("""
            SELECT COALESCE(SUM(total_amount),0.00) billed,COALESCE(SUM(paid_amount),0.00) paid,
            COALESCE(SUM(outstanding_amount),0.00) balance,COUNT(CASE WHEN outstanding_amount>0 AND due_date<? THEN 1 END) late
            """+where,Fields.today(),pid,first,dates.end());
        amount("Invoiced",r.money("billed"));amount("Verified on invoices",r.money("paid"));
        amount("Outstanding",r.money("balance"));metrics.put("Past due invoices",r.get("late"));
        metrics.put("Collection rate",ReportPeriod.percent(r.money("paid"),r.money("billed"))+"%");
        return new Detail("Rent collection","Invoice totals cover billing months touched by these dates and include payments verified so far. The chart uses payment dates. Cancelled invoices are excluded.",
            "Billing month,Invoice,Resident,Due date,Invoiced (INR),Paid (INR),Outstanding (INR),Status",
            "SELECT i.billing_month,i.invoice_number,u.full_name,i.due_date,i.total_amount,i.paid_amount,i.outstanding_amount,i.invoice_status"
            +where+" ORDER BY i.billing_month DESC,i.invoice_id DESC",pid,first,dates.end());
    }

    private Detail expenses()throws SQLException{
        var groups=db.list("""
            SELECT category label,SUM(amount) total FROM expenses WHERE property_id=? AND expense_date BETWEEN ? AND ?
            GROUP BY category ORDER BY total DESC,category
            """,pid,dates.start(),dates.end());
        extras.put("groups",groups);extras.put("portfolioCosts",analytics.portfolioCosts(dates));
        amount("Total expenses",groups.stream().map(r->r.money("total")).reduce(BigDecimal.ZERO,BigDecimal::add));
        metrics.put("Categories",groups.size());
        if(!groups.isEmpty())metrics.put("Top category",groups.get(0).str("label").replace('_',' '));
        return new Detail("Expense ledger","Expenses recorded for this property by expense date. Portfolio comparisons are shown separately.",
            "Date,Category,Description,Vendor,Method,Amount (INR)",
            "SELECT expense_date,category,description,vendor_name,payment_method,amount FROM expenses WHERE property_id=? AND expense_date BETWEEN ? AND ? ORDER BY expense_date DESC,expense_id DESC",
            pid,dates.start(),dates.end());
    }

    private Detail cash()throws SQLException{
        var r=analytics.cash(dates);
        amount("Verified income",r.money("income"));amount("Expenses",r.money("spending"));amount("Net cash flow",r.money("net"));
        extras.put("deposits",db.require("""
            SELECT COALESCE(SUM(IF(t.transaction_type='RECEIPT',t.amount,0)),0.00) received,
            COALESCE(SUM(IF(t.transaction_type='REFUND',t.amount,0)),0.00) refunded,
            COALESCE(SUM(IF(t.transaction_type='DEDUCTION',t.amount,0)),0.00) deducted
            FROM deposit_transactions t JOIN allocations a USING(allocation_id)
            LEFT JOIN deposit_transactions v ON v.reversal_of=t.deposit_transaction_id
            WHERE a.property_id=? AND t.transaction_type<>'REVERSAL' AND v.deposit_transaction_id IS NULL
            AND t.transaction_date BETWEEN ? AND ?
            """,pid,dates.start(),dates.end()));
        return new Detail("Operating cash flow","Verified payments less operating expenses, by transaction date. Deposits are shown separately and excluded from operating cash flow.",
            "Date,Type,Reference,Income (INR),Expense (INR),Net (INR)","""
            SELECT day_paid,kind,ref,received,spent,received-spent net FROM (
              SELECT t.payment_date day_paid,'Payment' kind,t.receipt_number ref,t.amount received,0.00 spent,t.payment_id seq
              FROM payments t JOIN invoices i USING(invoice_id) WHERE i.property_id=? AND t.verification_status='VERIFIED'
              AND t.payment_date BETWEEN ? AND ?
              UNION ALL SELECT expense_date,'Expense',description,0.00,amount,expense_id FROM expenses
              WHERE property_id=? AND expense_date BETWEEN ? AND ?
            ) x ORDER BY day_paid DESC,kind,seq DESC
            """,pid,dates.start(),dates.end(),pid,dates.start(),dates.end());
    }

    private Detail residents()throws SQLException{
        var r=db.require("""
            SELECT COUNT(active_resident) residents, COUNT(CASE WHEN previous_allocation_id IS NULL AND joining_date BETWEEN ? AND ? THEN 1 END) admissions,
            COUNT(CASE WHEN allocation_status='CHECKED_OUT' AND actual_checkout_date BETWEEN ? AND ? THEN 1 END) departures,
            COUNT(CASE WHEN active_bed IS NOT NULL AND COALESCE(q.requested_checkout_date,a.expected_checkout_date)>=? THEN 1 END) upcoming
            FROM allocations a LEFT JOIN checkout_requests q ON q.open_for=a.allocation_id WHERE a.property_id=?
            """,dates.start(),dates.end(),dates.start(),dates.end(),Fields.today(),pid);
        metrics.put("Active now",r.get("residents"));metrics.put("New admissions",r.get("admissions"));
        metrics.put("Check-outs",r.get("departures"));metrics.put("Upcoming now",r.get("upcoming"));
        return new Detail("Accommodation history","Stays overlapping the selected dates. Transfers have separate history rows and do not count as new admissions. Active and upcoming counts are live.",
            "Resident,Room,Bed,Joined,Expected exit,Ended,Status","""
            SELECT u.full_name,r.room_number,b.bed_number,a.joining_date,COALESCE(q.requested_checkout_date,a.expected_checkout_date) expected,
            a.actual_checkout_date,a.allocation_status FROM allocations a JOIN users u ON u.user_id=a.resident_id
            JOIN beds b ON b.bed_id=a.bed_id JOIN rooms r ON r.room_id=b.room_id
            LEFT JOIN checkout_requests q ON q.open_for=a.allocation_id WHERE a.property_id=?
            AND a.joining_date<=? AND (a.actual_checkout_date IS NULL OR a.actual_checkout_date>=?)
            ORDER BY a.joining_date DESC,a.allocation_id DESC
            """,pid,dates.end(),dates.start());
    }

    private Detail complaints()throws SQLException{
        String where=" FROM complaints WHERE property_id=? AND created_at>=? AND created_at<? ";
        Object[] args={pid,dates.utcStart(),dates.utcLimit()};
        var r=db.require("""
            SELECT COUNT(*) n,COUNT(CASE WHEN complaint_status IN ('RESOLVED','CLOSED') THEN 1 END) resolved,
              ROUND(AVG(CASE WHEN complaint_status IN ('RESOLVED','CLOSED') THEN TIMESTAMPDIFF(SECOND,created_at,resolved_at)/3600 END),1) hours
            """+where,args);
        metrics.put("Total requests",r.get("n"));metrics.put("Open",r.id("n")-r.id("resolved"));metrics.put("Resolved or closed",r.get("resolved"));
        metrics.put("Avg. resolution",r.get("hours")==null?"—":r.str("hours")+" h");
        extras.put("groups",db.list("SELECT category label,COUNT(*) total"+where+"GROUP BY category ORDER BY total DESC,category",args));
        extras.put("issueMix",db.list("SELECT complaint_status label,COUNT(*) n"+where+"GROUP BY complaint_status ORDER BY complaint_status",args));
        return new Detail("Complaint history","Requests opened during these dates in India time. Resolution time runs from opening to the latest recorded resolution.",
            "Opened (IST),Title,Category,Priority,Status,Resolved (IST)","""
            SELECT CONVERT_TZ(created_at,'+00:00','+05:30') opened,title,category,priority,complaint_status,
            CONVERT_TZ(resolved_at,'+00:00','+05:30') resolved
            """+where+" ORDER BY created_at DESC,complaint_id DESC",args);
    }
}
