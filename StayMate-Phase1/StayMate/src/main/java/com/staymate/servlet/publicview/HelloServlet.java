package com.staymate.servlet.publicview;

import com.staymate.listener.DatabaseListener;
import com.staymate.service.DatabaseCheckService;
import com.staymate.util.DBConnection;
import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet(name = "HelloServlet", urlPatterns = "/hello")
public final class HelloServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    static final String VIEW = "/WEB-INF/views/public/hello.jsp";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Security-Policy",
                "default-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'");
        request.setAttribute("title", "StayMate | Environment check");
        request.setAttribute("greeting", "Hello, World!");
        var db = (DBConnection) getServletContext().getAttribute(DatabaseListener.KEY);
        request.setAttribute("dbStatus", new DatabaseCheckService().status(db));
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
