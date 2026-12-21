package com.staymate.service;

import com.staymate.dao.StayDao;
import com.staymate.util.DBConnection;
import com.staymate.util.Fields;
import java.sql.*;
import java.time.YearMonth;
import java.util.concurrent.*;
import java.util.logging.Logger;

/** Optional local worker. A property lock also serializes manual runs and check-in. */
public final class MonthlyBilling implements AutoCloseable {
    private static final Logger LOG=Logger.getLogger(MonthlyBilling.class.getName());
    private final ScheduledExecutorService clock=Executors.newSingleThreadScheduledExecutor(job->{
        Thread thread=new Thread(job,"StayMate-monthly-billing");thread.setDaemon(true);return thread;
    });
    private final DBConnection db;
    public MonthlyBilling(DBConnection db){
        this.db=db;
        clock.scheduleWithFixedDelay(this::process,2,3600,TimeUnit.SECONDS);
    }
    private void process(){
        try(var c=db.getConnection()){
            var dao=new StayDao(c);
            var ids=dao.list("SELECT property_id FROM properties WHERE property_status='ACTIVE' ORDER BY property_id");
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            for(var item:ids){
                if(Thread.currentThread().isInterrupted())return;
                long p=item.id("property_id");
                try {
                    var property=dao.first("SELECT owner_id FROM properties WHERE property_id=? AND property_status='ACTIVE' FOR UPDATE",p);
                    if(property!=null){
                        long owner=property.id("owner_id");
                        int n=BillingService.generate(dao,p,owner,YearMonth.from(Fields.today()));
                        if(n>0)dao.change("INSERT INTO audit_logs(user_id,property_id,action_type,entity_type,entity_id,safe_change_summary) VALUES(?,?,'AUTO_RENT','PROPERTY',?,?)",
                            owner,p,p,"Scheduled invoices created: "+n);
                    }
                    c.commit();
                } catch(SQLException|RuntimeException failure){
                    c.rollback();LOG.warning("Scheduled rent rolled back for property "+p);
                }
            }
        } catch(SQLException|RuntimeException ex){LOG.warning("Scheduled rent unavailable. Check connection and grants.");}
    }
    @Override public void close(){
        clock.shutdownNow();
        try{clock.awaitTermination(6,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}
    }
}
