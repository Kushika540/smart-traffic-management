package com.smarttraffic.web;

import com.smarttraffic.db.DB;
import com.smarttraffic.service.DashboardQueries;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;

import java.io.IOException;

/** /dashboard: loads live data and hands it to dashboard.jsp (MVC: servlet = controller, JSP = view). */
public class DashboardServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        HttpSession s = req.getSession(false);
        if (s == null || s.getAttribute("user") == null) {     // not logged in
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        req.setAttribute("kpis", DashboardQueries.kpis());
        req.setAttribute("intersections", DB.query(DashboardQueries.LIVE_INTERSECTIONS));
        req.setAttribute("signboards", DB.query(
                "SELECT location, message_type, message FROM digital_signboards ORDER BY updated_at DESC LIMIT 8"));
        req.setAttribute("violations", DB.query(
                "SELECT v.detected_at, i.name, v.violation_type, v.vehicle_number, v.confidence, v.verification "
                + "FROM traffic_violations v JOIN traffic_intersections i ON i.intersection_id = v.intersection_id "
                + "ORDER BY v.violation_id DESC LIMIT 8"));
        req.getRequestDispatcher("/WEB-INF/jsp/dashboard.jsp").forward(req, res);
    }
}
