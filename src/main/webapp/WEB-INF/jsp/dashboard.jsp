<%@ page contentType="text/html;charset=UTF-8" import="java.util.List, com.smarttraffic.service.*" %>
<%!
    // Escape text before putting it into HTML (prevents XSS)
    String esc(Object o) {
        if (o == null) return "-";
        return o.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
%>
<%
    Session.User user = (Session.User) session.getAttribute("user");
    DashboardQueries.Kpis k = (DashboardQueries.Kpis) request.getAttribute("kpis");
    List<Object[]> inters = (List<Object[]>) request.getAttribute("intersections");
    List<Object[]> boards = (List<Object[]>) request.getAttribute("signboards");
    List<Object[]> viols = (List<Object[]>) request.getAttribute("violations");
%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <meta http-equiv="refresh" content="5">
    <title>Smart Traffic - Web Dashboard</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/style.css">
</head>
<body>
<header>
    <div><strong>Smart Traffic</strong> <span class="muted">City Operations &middot; live, refreshes every 5 s</span></div>
    <div><%= esc(user.fullName()) %> (<%= esc(user.role()) %>) &middot; <a href="<%= request.getContextPath() %>/logout">Logout</a></div>
</header>
<main>
    <section class="kpis">
        <div class="card"><span><%= k.intersections() %></span>Intersections</div>
        <div class="card"><span><%= k.nodesOnline() %>/<%= k.nodesTotal() %></span>Edge nodes online</div>
        <div class="card"><span><%= k.detectionsToday() %></span>AI detections today</div>
        <div class="card"><span><%= k.pendingViolations() %></span>Violations to verify</div>
        <div class="card"><span><%= k.activeEmergencies() %></span>Emergency overrides</div>
        <div class="card"><span><%= k.openIncidents() %></span>Open incidents</div>
    </section>

    <h2>Live intersections</h2>
    <div class="scroll"><table>
        <tr><th>Intersection</th><th>Edge node</th><th>Signal mode</th><th>Congestion</th><th>Predicted</th>
            <th>Occupancy %</th><th>Queue</th><th>Speed km/h</th></tr>
        <% for (Object[] r : inters) { %>
        <tr>
            <td><%= esc(r[1]) %></td>
            <td><%= esc(r[2]) %> <span class="tag <%= esc(r[3]) %>"><%= esc(r[3]) %></span></td>
            <td><%= esc(r[4]) %></td>
            <td><span class="lvl <%= esc(r[5]) %>"><%= esc(r[5]) %></span></td>
            <td><span class="lvl <%= esc(r[6]) %>"><%= esc(r[6]) %></span></td>
            <td><%= esc(r[7]) %></td><td><%= esc(r[8]) %></td><td><%= esc(r[9]) %></td>
        </tr>
        <% } %>
    </table></div>

    <div class="two">
        <div>
            <h2>Signboards</h2>
            <table>
                <tr><th>Location</th><th>Type</th><th>Message</th></tr>
                <% for (Object[] r : boards) { %>
                <tr><td><%= esc(r[0]) %></td><td><%= esc(r[1]) %></td><td><%= esc(r[2]) %></td></tr>
                <% } %>
            </table>
        </div>
        <div>
            <h2>Latest AI violations</h2>
            <table>
                <tr><th>Time</th><th>Where</th><th>Type</th><th>Vehicle</th><th>Conf.</th><th>Status</th></tr>
                <% for (Object[] r : viols) { %>
                <tr><td><%= esc(r[0]) %></td><td><%= esc(r[1]) %></td><td><%= esc(r[2]) %></td>
                    <td><%= esc(r[3]) %></td><td><%= esc(r[4]) %></td><td><%= esc(r[5]) %></td></tr>
                <% } %>
            </table>
        </div>
    </div>
</main>
</body>
</html>
