package com.staymate.listener;

import com.staymate.util.DBConnection;
import com.staymate.service.MonthlyBilling;
import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import java.sql.DriverManager;
import java.sql.SQLException;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public final class DatabaseListener implements ServletContextListener {
    private MonthlyBilling billing;
    public static final String KEY = DBConnection.class.getName();

    @Override public void contextInitialized(ServletContextEvent event) {
        javax.imageio.ImageIO.scanForPlugins();
        var context = event.getServletContext();
        try {
            var db = new DBConnection(System.getenv("STAYMATE_DB_PASSWORD"),
                                      System.getenv("STAYMATE_DB_PORT"));
            context.setAttribute(KEY, db);
            if(Boolean.parseBoolean(System.getenv("STAYMATE_AUTO_RENT"))) billing=new MonthlyBilling(db);
        } catch (IllegalArgumentException ex) {
            context.log("StayMate: check STAYMATE_DB_PASSWORD and STAYMATE_DB_PORT.");
        }
    }

    @Override public void contextDestroyed(ServletContextEvent event) {
        var context = event.getServletContext();
        if (context.getAttribute(KEY) instanceof DBConnection db) {
            if(billing!=null)billing.close();
            context.removeAttribute(KEY);
            db.close();
            // Release only resources owned by this WAR when Eclipse republishes it.
            if (AbandonedConnectionCleanupThread.class.getClassLoader() == getClass().getClassLoader()) {
                AbandonedConnectionCleanupThread.checkedShutdown();
            }
            DriverManager.drivers().filter(d -> d.getClass().getClassLoader() == getClass().getClassLoader())
                    .forEach(d -> {
                        try { DriverManager.deregisterDriver(d); }
                        catch (SQLException e) { context.log("JDBC driver cleanup failed."); }
                    });
        }
    }
}
