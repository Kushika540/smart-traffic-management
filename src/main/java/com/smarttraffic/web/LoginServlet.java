package com.smarttraffic.web;

import com.smarttraffic.service.AuthService;
import com.smarttraffic.service.Session;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;

import java.io.IOException;

/** /login: GET shows the form, POST checks the password and starts an HTTP session. */
public class LoginServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Session.User user = AuthService.login(req.getParameter("username"), req.getParameter("password"), "WEB");
        if (user == null) {
            req.setAttribute("error", "Invalid username or password");
            req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, res);
            return;
        }
        if (req.getSession(false) != null) req.changeSessionId();   // protects against session fixation                        // protects against session fixation
        req.getSession().setAttribute("user", user);
        res.sendRedirect(req.getContextPath() + "/dashboard");
    }
}
