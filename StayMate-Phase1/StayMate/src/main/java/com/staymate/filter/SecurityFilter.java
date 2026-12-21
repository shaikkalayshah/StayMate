package com.staymate.filter;

import com.staymate.dao.UserDao;
import com.staymate.listener.DatabaseListener;
import com.staymate.util.*;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.util.Set;

@WebFilter("/*")
public final class SecurityFilter extends HttpFilter {
    private static final long serialVersionUID = 1L;
    private static final Set<String> PUBLIC = Set.of("/", "/index.jsp","/login","/register",
            "/forgot-password","/reset-password","/privacy","/terms","/properties","/property/details","/photo");

    public static void reject(HttpServletRequest req,HttpServletResponse res,int code,String message)
            throws ServletException, IOException {
        res.setStatus(code);
        req.setAttribute("problem",message);
        req.setAttribute("title","StayMate | Request error");
        req.getRequestDispatcher("/WEB-INF/views/auth/error.jsp").forward(req,res);
    }

    @Override protected void doFilter(HttpServletRequest req,HttpServletResponse res,FilterChain chain)
            throws IOException,ServletException {
        req.setCharacterEncoding("UTF-8");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("X-Content-Type-Options","nosniff");
        res.setHeader("X-Frame-Options","DENY");
        res.setHeader("Referrer-Policy","no-referrer");
        res.setHeader("Content-Security-Policy","default-src 'self'; object-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'");
        String path = req.getServletPath();
        if (path.startsWith("/assets/") || path.startsWith("/webjars/")) {
            chain.doFilter(req,res);
            return;
        }
        res.setHeader("Cache-Control","no-store");
        if (!Set.of("GET","POST","HEAD").contains(req.getMethod())) {
            res.setStatus(405);
            return;
        }
        HttpSession session = req.getSession();
        if (session.getAttribute("csrf")==null) session.setAttribute("csrf",PasswordUtil.randomToken());
        String submitted = null;
        try { if (req.getMethod().equals("POST")) submitted=req.getParameter("csrf"); }
        catch (IllegalStateException tooLarge) { reject(req,res,413,"Use a photo up to 5 MB."); return; }
        if (req.getMethod().equals("POST") && !session.getAttribute("csrf").equals(submitted)) {
            reject(req,res,403,"This form expired. Open a fresh page and try again.");
            return;
        }
        if (path.equals("/hello")) {
            if (!java.net.InetAddress.getByName(req.getRemoteAddr()).isLoopbackAddress()) res.setStatus(404);
            else chain.doFilter(req,res);
            return;
        }
        var db = (DBConnection)getServletContext().getAttribute(DatabaseListener.KEY);
        if (session.getAttribute("uid") instanceof Long uid) {
            if (db==null) { reject(req,res,503,"Check the database configuration."); return; }
            try (var c = db.getConnection()) {
                var dao = new UserDao();
                var account = dao.active(c,uid);
                if (account==null || !MessageDigest.isEqual(account.stamp(),(byte[])session.getAttribute("stamp"))) {
                    session.invalidate();
                    res.sendRedirect(req.getContextPath()+"/login");
                    return;
                }
                var user = account.user();
                req.setAttribute("current",user);
                req.setAttribute("home",user.home());
                req.setAttribute("role",user.role());
                req.setAttribute("displayName",user.name());
                if (path.equals("/index.jsp") || path.equals("/") || path.equals("/login") || path.equals("/register")) {
                    res.sendRedirect(req.getContextPath()+user.home());
                    return;
                }
                if (!PUBLIC.contains(path) && !path.equals("/logout")) {
                    if (!path.equals(user.home())) {
                        reject(req,res,403,"Your account cannot open this page.");
                        return;
                    }
                    String value = req.getParameter("propertyId");
                    long requested = 0;
                    if (value!=null) {
                        try { requested = Long.parseLong(value); }
                        catch (NumberFormatException bad) { requested = -1; }
                        if (requested<=0) { reject(req,res,400,"Invalid property number."); return; }
                    }
                    var properties = dao.properties(c,user,requested);
                    if (requested>0 && properties.isEmpty()) {
                        reject(req,res,403,"You do not have access to this property.");
                        return;
                    }
                    req.setAttribute("properties",properties);
                    req.setAttribute("selected",requested>0);
                }
            } catch (SQLException e) {
                reject(req,res,503,"Account verification is unavailable. Try again later.");
                return;
            }
        } else if (!PUBLIC.contains(path)) {
            res.sendRedirect(req.getContextPath()+"/login");
            return;
        }
        chain.doFilter(req,res);
    }
}
