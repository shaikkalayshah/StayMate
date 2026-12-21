package com.staymate.servlet.auth;

import com.staymate.listener.DatabaseListener;
import com.staymate.model.User;
import com.staymate.service.*;
import com.staymate.util.*;
import com.staymate.filter.SecurityFilter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;

@WebServlet({"/login","/register","/forgot-password","/reset-password","/terms","/privacy","/logout",
    "/owner/dashboard","/manager/dashboard","/resident/dashboard"})
public final class AuthServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AttemptLimiter attempts = new AttemptLimiter();

    private String field(HttpServletRequest req,String name) {
        String value = req.getParameter(name);
        return value==null ? "" : value;
    }

    private void redirect(HttpServletRequest req,HttpServletResponse res,String path,String notice) throws IOException {
        if (notice!=null) req.getSession().setAttribute("notice",notice);
        res.sendRedirect(req.getContextPath()+path);
    }

    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res) throws IOException,ServletException {
        if (req.getServletPath().equals("/logout")) { res.setStatus(405); return; }
        var session = req.getSession();
        req.setAttribute("notice",session.getAttribute("notice"));
        session.removeAttribute("notice");
        render(req,res);
    }

    private void render(HttpServletRequest req,HttpServletResponse res) throws IOException,ServletException {
        String page = req.getServletPath().substring(1);
        if (page.endsWith("/dashboard")) {
            page = "dashboard";
            User user = (User)req.getAttribute("current");
            req.setAttribute("displayName",user.name());
            req.setAttribute("email",user.email());
            req.setAttribute("phone",user.phone());
            req.setAttribute("role",switch(user.role()) {
                case "OWNER" -> "Property owner";
                case "MANAGER" -> "Property manager";
                default -> "Resident";
            });
        }
        req.setAttribute("mode",ResetDelivery.mode());
        req.setAttribute("page",page);
        req.setAttribute("title","StayMate | "+page.replace('-',' '));
        req.getRequestDispatcher("/WEB-INF/views/auth/account.jsp").forward(req,res);
    }

    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res) throws IOException,ServletException {
        String path = req.getServletPath();
        if (path.equals("/logout")) {
            req.getSession().invalidate();
            redirect(req,res,"/login","You have logged out.");
            return;
        }
        var db = (DBConnection)getServletContext().getAttribute(DatabaseListener.KEY);
        if (db==null) { SecurityFilter.reject(req,res,503,"Check the database configuration."); return; }
        String email = field(req,"email").strip().toLowerCase(Locale.ROOT);
        String password = field(req,"password");
        String confirm = field(req,"confirm");
        long now = System.currentTimeMillis();
        if (!attempts.allow(path+"|ip|"+req.getRemoteAddr(),30,now) || email.length()>254 ||
                !attempts.allow(path+"|account|"+email,path.equals("/forgot-password") ? 3 : 6,now)) {
            res.setHeader("Retry-After","600");
            SecurityFilter.reject(req,res,429,"Too many attempts. Please wait 10 minutes.");
            return;
        }
        var service = new AuthenticationService(db);
        try {
            switch (path) {
                case "/register" -> {
                    User user = AuthenticationService.validateUser(field(req,"name"),email,field(req,"phone"),
                            field(req,"role"),field(req,"terms").equals("yes"));
                    service.register(user,password,confirm);
                    redirect(req,res,"/login","Account created. Log in to continue.");
                }
                case "/login" -> {
                    var account = service.login(email,password);
                    if (account==null) throw new IllegalArgumentException("Email or password is incorrect.");
                    req.getSession().invalidate();
                    var fresh = req.getSession(true);
                    fresh.setAttribute("uid",account.user().id());
                    fresh.setAttribute("stamp",account.stamp());
                    fresh.setAttribute("csrf",PasswordUtil.randomToken());
                    redirect(req,res,account.user().home(),null);
                }
                case "/forgot-password" -> {
                    if (ResetDelivery.mode().equals("off"))
                        throw new IllegalArgumentException("Password delivery is not configured. Contact the operator.");
                    service.recovery(email,null,null,null);
                    redirect(req,res,"/reset-password",ResetDelivery.mode().equals("local")
                            ? "For an active account, check the local StayMate outbox. No email is sent in local mode."
                            : "If the account is eligible, check your inbox for a reset code.");
                }
                case "/reset-password" -> {
                    if (!service.recovery(email,field(req,"code").strip(),password,confirm))
                        throw new IllegalArgumentException("This code is invalid or expired. Request a new one.");
                    req.getSession().invalidate();
                    redirect(req,res,"/login","Password updated. Log in with your new password.");
                }
                default -> res.setStatus(405);
            }
        } catch (IllegalArgumentException invalid) {
            res.setStatus(400);
            req.setAttribute("error",invalid.getMessage());
            render(req,res);
        } catch (SQLException ex) {
            log("Account operation failed. SQLState="+ex.getSQLState()+" code="+ex.getErrorCode());
            SecurityFilter.reject(req,res,503,"Account service unavailable. Check the database permissions.");
        }
    }
}
