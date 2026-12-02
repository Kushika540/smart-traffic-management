<%@ page contentType="text/html;charset=UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Smart Traffic - Login</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/style.css">
</head>
<body class="center">
<form class="card login" method="post" action="<%= request.getContextPath() %>/login">
    <h1>Smart Traffic</h1>
    <p class="muted">AI-Powered Traffic Management &middot; Edge Computing</p>
    <% if (request.getAttribute("error") != null) { %>
        <p class="error"><%= request.getAttribute("error") %></p>
    <% } %>
    <label>Username <input name="username" required autofocus></label>
    <label>Password <input name="password" type="password" required></label>
    <button type="submit">Sign in</button>
</form>
</body>
</html>
