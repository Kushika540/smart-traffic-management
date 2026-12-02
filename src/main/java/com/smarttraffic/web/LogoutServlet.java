package com.smarttraffic.web;

import com.smarttraffic.service.AuthService;
import com.smarttraffic.service.Session;
import jakarta.servlet.http.*;

import java.io.IOException;

public class LogoutServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession s = req.getSession(false);
        if (s != null) {
            if (s.getAttribute("user") instanceof Session.User u) AuthService.logout(u.username(), "WEB");
            s.invalidate();
        }
        res.sendRedirect(req.getContextPath() + "/login");
    }
}
