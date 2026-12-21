package com.staymate.util;
import com.staymate.dao.StayDao;
import java.util.*;
import java.util.stream.Collectors;
import java.io.PrintWriter;
public final class Report {
    private Report(){}
    public static String cell(Object value){
        String s=Objects.toString(value,"").replaceAll("[\\r\\n\\t]+"," ");
        if(s.stripLeading().matches("^[=+@-].*"))s="'"+s;
        return "\""+s.replace("\"","\"\"")+"\"";
    }
    public static void write(PrintWriter out,String type,List<StayDao.Row> rows){
        String fields=type.equals("rent")?"invoice_number,full_name,room_number,bed_number,billing_month,due_date,base_rent,total_amount,paid_amount,outstanding_amount,invoice_status":
            "expense_date,category,description,amount,payment_method,vendor_name,transaction_reference,full_name";
        out.print("\ufeff"+fields+"\r\n");
        for(var row:rows){
            // MySQL keeps the original charge on a cancelled invoice for audit history.
            boolean cancelled=type.equals("rent") && "CANCELLED".equals(row.get("invoice_status"));
            out.print(Arrays.stream(fields.split(","))
                .map(k->cell(cancelled && k.equals("outstanding_amount")?"0.00":row.get(k)))
                .collect(Collectors.joining(","))+"\r\n");
        }
    }
}
