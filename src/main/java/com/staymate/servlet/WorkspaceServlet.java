package com.staymate.servlet;

import com.staymate.dao.*;
import com.staymate.filter.SecurityFilter;
import com.staymate.listener.DatabaseListener;
import com.staymate.model.User;
import com.staymate.service.*;
import com.staymate.util.*;
import jakarta.servlet.*;
import jakarta.servlet.annotation.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.*;

@WebServlet({"/owner/dashboard","/manager/dashboard","/resident/dashboard","/properties","/property/details","/photo"})
@MultipartConfig(maxFileSize=5242880,maxRequestSize=5500000)
public final class WorkspaceServlet extends HttpServlet {
    private static final long serialVersionUID=1L;
    private static final Set<String> TABS=Set.of("overview","new","settings","rooms","requests","residents","departures");

    private DBConnection database() { return (DBConnection)getServletContext().getAttribute(DatabaseListener.KEY); }

    private void expire(Connection c) throws SQLException {
        c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
        c.setAutoCommit(false);
        try {
            new AccommodationService(new StayDao(c)).expire();
            c.commit();
        } catch(SQLException | RuntimeException e) { c.rollback(); throw e; }
        c.setAutoCommit(true);
    }

    private void photo(StayDao d,User user,long image,HttpServletResponse res) throws SQLException,IOException {
        long id=user==null ? 0 : user.id();
        var row=d.first("""
            SELECT x.jpeg FROM property_photo_data x JOIN property_images i USING(image_id) JOIN properties p USING(property_id)
            WHERE x.image_id=? AND p.property_status='ACTIVE' AND (p.publication_status='PUBLISHED' OR p.owner_id=? OR
            EXISTS(SELECT 1 FROM property_managers m WHERE m.property_id=p.property_id AND m.manager_id=? AND m.active=1))
            """,image,id,id);
        if(row==null) {res.setStatus(404);return;}
        res.setContentType("image/jpeg");
        res.getOutputStream().write((byte[])row.get("jpeg"));
    }

    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        var f=new Fields(req.getParameterMap());
        var user=(User)req.getAttribute("current");
        if(database()==null) {SecurityFilter.reject(req,res,503,"Check your database settings.");return;}
        var m=new HashMap<String,Object>();
        String view="staff";
        try(var c=database().getConnection()) {
            var d=new StayDao(c);
            if(req.getServletPath().equals("/photo")) {
                if(f.yes("self")) {
                    if(user==null || !user.role().equals("RESIDENT")) {res.setStatus(404);return;}
                    var row=d.first("SELECT jpeg FROM resident_photo_data WHERE user_id=?",user.id());
                    if(row==null) {res.setStatus(404);return;}
                    res.setContentType("image/jpeg");
                    res.getOutputStream().write((byte[])row.get("jpeg"));
                } else photo(d,user,f.id("id"),res);
                return;
            }
            expire(c);
            var queries=new WorkspaceDao(d);
            switch(req.getServletPath()) {
                case "/properties" -> { view="properties";queries.discover(m,f); }
                case "/property/details" -> { view="details";queries.listing(m,f); }
                case "/resident/dashboard" -> {
                    view="resident";m.put("email",user.email());m.put("phone",user.phone());
                    queries.resident(m,user.id());
                    m.put("hasAvatar",d.first("SELECT user_id FROM resident_photo_data WHERE user_id=?",user.id())!=null);
                }
                default -> {
                    String tab=TABS.contains(f.get("tab"))?f.get("tab"):"overview";
                    var accessible=new UserDao().properties(c,user,0);
                    long p=f.get("propertyId").isEmpty()?(accessible.isEmpty()?0:((Number)accessible.get(0).get("id")).longValue()):f.id("propertyId");
                    if(p>0 && new UserDao().properties(c,user,p).isEmpty()) throw new SecurityException();
                    if(tab.equals("new")) p=0;
                    m.put("pid",p);
                    m.put("tab",tab);
                    queries.staff(m,user,p,tab,f);
                }
            }
        } catch(SQLException e) { failure(req,res,e);return; }
        catch(SecurityException e) { SecurityFilter.reject(req,res,403,"This property is not accessible.");return; }
        catch(IllegalArgumentException e) { SecurityFilter.reject(req,res,400,e.getMessage());return; }
        m.forEach(req::setAttribute);
        req.setAttribute("title","StayMate | "+view);
        req.setAttribute("today",Fields.today());
        req.setAttribute("amenities",PropertyService.AMENITIES);
        req.setAttribute("filters",java.util.Arrays.asList(f.values().getOrDefault("amenity",new String[0])));
        req.setAttribute("notice",req.getSession().getAttribute("notice"));
        req.getSession().removeAttribute("notice");
        req.getRequestDispatcher("/WEB-INF/views/stays/"+view+".jsp").forward(req,res);
    }

    private void failure(HttpServletRequest req,HttpServletResponse res,SQLException e) throws IOException,ServletException {
        log("StayMate SQL state "+e.getSQLState()+" code "+e.getErrorCode());
        SecurityFilter.reject(req,res, e.getErrorCode()==1062?409:503,
            e.getErrorCode()==1062?"That number or reservation is already in use. Refresh and try again.":
            "Could not complete the operation. Check the database connection and Phase 4–5 grants.");
    }

    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res) throws IOException,ServletException {
        var user=(User)req.getAttribute("current");
        if(user==null || !req.getServletPath().equals(user.home())) { res.setStatus(405);return; }
        Fields f=new Fields(req.getParameterMap());
        try {
            byte[] photo=null;
            if(f.get("op").equals("avatar")) {
                if(!user.role().equals("RESIDENT")) throw new SecurityException();
                photo=Photo.read(req.getPart("image"));
            } else if(f.get("op").equals("upload")) {
                if(!user.role().equals("OWNER")) throw new SecurityException();
                photo=Photo.read(req.getPart("image"));
            }
            StayService.Result result;
            try(var c=database().getConnection()) {
                expire(c);
                c.setAutoCommit(false);
                try {
                    result=new StayService(new StayDao(c)).execute(user,f,photo);
                    c.commit();
                } catch(SQLException | RuntimeException e) { c.rollback();throw e; }
            }
            req.getSession().setAttribute("notice",result.message());
            res.sendRedirect(req.getContextPath()+user.home()+"?tab="+result.tab()+(result.property()>0?"&propertyId="+result.property():""));
        } catch(SQLException e) { failure(req,res,e); }
        catch(SecurityException e) { SecurityFilter.reject(req,res,403,"This action is restricted."); }
        catch(IllegalArgumentException e) { SecurityFilter.reject(req,res,400,e.getMessage()); }
    }
}
