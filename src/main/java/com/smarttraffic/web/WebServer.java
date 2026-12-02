package com.smarttraffic.web;

import com.smarttraffic.config.AppConfig;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;

import java.io.File;

/**
 * Embedded Tomcat: the web dashboard and the edge API run inside this Java program,
 * so no separate Tomcat installation is needed.
 */
public final class WebServer {
    private static Tomcat tomcat;

    private WebServer() {}

    public static void start() throws LifecycleException {
        tomcat = new Tomcat();
        tomcat.setPort(AppConfig.getInt("web.port"));
        tomcat.setBaseDir(new File("target/tomcat").getAbsolutePath());
        tomcat.getConnector();

        Context ctx = tomcat.addWebapp("", new File("src/main/webapp").getAbsolutePath());
        add(ctx, "api", new DetectionApiServlet(), "/api/detections");
        add(ctx, "login", new LoginServlet(), "/login");
        add(ctx, "logout", new LogoutServlet(), "/logout");
        add(ctx, "dashboard", new DashboardServlet(), "/dashboard");
        tomcat.start();
    }

    private static void add(Context ctx, String name, jakarta.servlet.Servlet servlet, String path) {
        Tomcat.addServlet(ctx, name, servlet);
        ctx.addServletMappingDecoded(path, name);
    }

    public static void stop() {
        try { if (tomcat != null) tomcat.stop(); } catch (LifecycleException ignored) { }
    }
}
