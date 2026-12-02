package com.smarttraffic.web;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.smarttraffic.config.AppConfig;
import com.smarttraffic.edge.EdgePayload;
import com.smarttraffic.service.TrafficService;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * REST endpoint  POST /api/detections
 * Edge nodes send their AI results here as JSON; the reply is the signal plan to apply.
 * Any device (even a real Python/YOLO program on a Raspberry Pi) can use this endpoint.
 */
public class DetectionApiServlet extends HttpServlet {
    private static final Gson GSON = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.setContentType("application/json");
        if (!AppConfig.get("edge.apiKey").equals(req.getHeader("X-Edge-Key"))) {
            res.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid edge key");
            return;
        }
        if (TrafficService.isApiPaused()) {          // demo of a network outage
            res.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Server link paused");
            return;
        }
        try {
            EdgePayload payload = GSON.fromJson(req.getReader(), EdgePayload.class);
            if (payload == null || payload.nodeId == null || payload.roads == null || payload.roads.isEmpty()) {
                res.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing nodeId or roads");
                return;
            }
            res.getWriter().write(GSON.toJson(TrafficService.process(payload)));
        } catch (JsonSyntaxException e) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, "Bad JSON");
        } catch (RuntimeException e) {
            res.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }
}
