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
    private static final Set<String> TABS=Set.of("reports","overview","new","settings","rooms","requests","residents","departures");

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

    @SuppressWarnings("unchecked")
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
            if(f.get("tab").equals("reports") && (user==null || !user.role().equals("OWNER") || !req.getServletPath().equals(user.home())))
                throw new SecurityException();
            expire(c);
            var queries=new WorkspaceDao(d);
            switch(req.getServletPath()) {
                case "/properties" -> { view="properties";queries.discover(m,f); }
                case "/property/details" -> { view="details";queries.listing(m,f); }
                case "/resident/dashboard" -> {
                    String section=Operations.TABS.contains(f.get("tab"))?f.get("tab"):"overview";
                    if(f.get("tab").equals("stay"))section="stay";
                    m.put("tab",section);
                    view="resident";m.put("email",user.email());m.put("phone",user.phone());
                    queries.resident(m,user.id());
                    m.put("hasAvatar",d.first("SELECT user_id FROM resident_photo_data WHERE user_id=?",user.id())!=null);
                }
                default -> {
                    String tab=Operations.TABS.contains(f.get("tab")) || TABS.contains(f.get("tab"))?f.get("tab"):"overview";
                    var accessible=new UserDao().properties(c,user,0);
                    long p=f.get("propertyId").isEmpty()?(accessible.isEmpty()?0:((Number)accessible.get(0).get("id")).longValue()):f.id("propertyId");
                    if(p>0 && new UserDao().properties(c,user,p).isEmpty()) throw new SecurityException();
                    if(tab.equals("new")) p=0;
                    m.put("pid",p);
                    m.put("tab",tab);
                    queries.staff(m,user,p,tab,f);
                }
            }
            if(user!=null && req.getServletPath().equals(user.home())){
                long property=((Number)m.getOrDefault("pid",0)).longValue();
                String section=(String)m.get("tab");
                var desk=new DeskDao(d,f,user,property,m,section);
                if(!f.get("image").isBlank()){
                    byte[] jpeg=desk.image(f.get("image"),f.id("id"));
                    res.setContentType("image/jpeg");res.getOutputStream().write(jpeg);return;
                }
                if("payments".equals(section) && f.values().containsKey("receipt")){
                    var receipt=desk.verifiedReceipt(f.id("receipt"));
                    if(receipt==null) {
                        SecurityFilter.reject(req,res,404,"This receipt is unavailable. Refresh Payments and receipts.");
                        return;
                    }
                    m.put("receipt",receipt);
                    view="receipt";
                } else {
                    desk.load();
                }
                if(property>0 && "overview".equals(section) && !user.role().equals("RESIDENT")){
                    var period=ReportPeriod.read(f);
                    new AnalyticsDao(d,user,property).dashboard(m,period,!f.get("from").isBlank());
                }
                if("reports".equals(section) && property>0){
                    var reports=new OwnerReports(d,user,property,f);
                    if(f.yes("export")){
                        res.setContentType("text/csv;charset=UTF-8");
                        res.setHeader("Content-Disposition","attachment; filename="+reports.filename());
                        reports.export(res.getWriter(),((StayDao.Row)m.get("prop")).str("property_name"));
                        return;
                    }
                    reports.load(m,f);
                } else if(f.yes("export")){
                    if(!user.role().equals("OWNER") || property==0 || !Set.of("rent","expenses").contains(section))throw new SecurityException();
                    res.setContentType("text/csv;charset=UTF-8");
                    res.setHeader("Content-Disposition","attachment; filename=StayMate-"+section+".csv");
                    Report.write(res.getWriter(),section,(List<StayDao.Row>)m.get("rows"));
                    return;
                }
            }
        } catch(SQLException e) { failure(req,res,e);return; }
        catch(SecurityException e) { SecurityFilter.reject(req,res,403,"This property is not accessible.");return; }
        catch(IllegalArgumentException e) { SecurityFilter.reject(req,res,400,e.getMessage());return; }
        m.forEach(req::setAttribute);
        req.setAttribute("workspace",view.equals("staff") || view.equals("resident"));
        req.setAttribute("title","StayMate | "+(m.containsKey("tab")?m.get("tab"):view));
        req.setAttribute("submission",UUID.randomUUID().toString());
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
            e.getErrorCode()==1062?"This record or submission already exists. Refresh to see the latest status.":
            "Could not complete the operation. Check the database connection and Phase 6–8 grants.");
    }

    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res) throws IOException,ServletException {
        var user=(User)req.getAttribute("current");
        if(user==null || !req.getServletPath().equals(user.home())) { res.setStatus(405);return; }
        Fields f=new Fields(req.getParameterMap());
        try {
            byte[] photo=null;
            if(Set.of("pay","expense","complain").contains(f.get("op")) && req.getContentType()!=null && req.getContentType().startsWith("multipart/")){
                var part=req.getPart("image");
                if(part!=null && part.getSize()>0) photo=Photo.read(part);
            } else if(f.get("op").equals("avatar")) {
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
                    var dao=new StayDao(c);
                    result=f.yes("desk")?new Operations(dao,user,f,photo).execute():new StayService(dao).execute(user,f,photo);
                    c.commit();
                } catch(SQLException | RuntimeException e) { c.rollback();throw e; }
            }
            if(f.yes("desk") && f.get("op").equals("changePassword")){
                req.getSession().invalidate();res.sendRedirect(req.getContextPath()+"/login");return;
            }
            req.getSession().setAttribute("notice",result.message());
            res.sendRedirect(req.getContextPath()+user.home()+"?tab="+result.tab()+(result.tab().equals("menu") && !f.get("day").isEmpty()?"&day="+f.date("day"):result.tab().equals("expenses")?"&month="+java.time.YearMonth.from(f.date("date")):"")+(result.property()>0?"&propertyId="+result.property():""));
        } catch(SQLException e) { failure(req,res,e); }
        catch(SecurityException e) { SecurityFilter.reject(req,res,403,"This action is restricted."); }
        catch(IllegalArgumentException e) { SecurityFilter.reject(req,res,400,e.getMessage()); }
    }
}
