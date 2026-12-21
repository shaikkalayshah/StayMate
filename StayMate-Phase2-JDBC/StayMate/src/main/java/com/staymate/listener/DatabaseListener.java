package com.staymate.listener;

import com.staymate.util.DBConnection;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public final class DatabaseListener implements ServletContextListener {
    public static final String KEY = DBConnection.class.getName();

    @Override public void contextInitialized(ServletContextEvent event) {
        var context = event.getServletContext();
        try {
            var db = new DBConnection(System.getenv("STAYMATE_DB_PASSWORD"),
                                      System.getenv("STAYMATE_DB_PORT"));
            context.setAttribute(KEY, db);
        } catch (IllegalArgumentException ex) {
            context.log("StayMate: check STAYMATE_DB_PASSWORD and STAYMATE_DB_PORT.");
        }
    }

    @Override public void contextDestroyed(ServletContextEvent event) {
        var context = event.getServletContext();
        if (context.getAttribute(KEY) instanceof DBConnection db) {
            context.removeAttribute(KEY);
            db.close();
        }
    }
}
