package com.smarttraffic.edge;

import com.google.gson.Gson;
import com.smarttraffic.config.AppConfig;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Sends edge results to the server's REST endpoint, exactly as a real device would over the network. */
public class EdgeClient {
    private static final Gson GSON = new Gson();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final URI endpoint = URI.create("http://localhost:" + AppConfig.get("web.port") + "/api/detections");

    public EdgePayload.SignalPlan send(String json) throws EdgeLinkDownException {
        HttpRequest req = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("X-Edge-Key", AppConfig.get("edge.apiKey"))
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        try {
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) throw new EdgeLinkDownException("Server replied HTTP " + res.statusCode(), null);
            return GSON.fromJson(res.body(), EdgePayload.SignalPlan.class);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EdgeLinkDownException("Interrupted", e);
        } catch (java.io.IOException e) {
            throw new EdgeLinkDownException("Server unreachable: " + e.getMessage(), e);
        }
    }

    public static String toJson(EdgePayload p) { return GSON.toJson(p); }
    public static EdgePayload fromJson(String json) { return GSON.fromJson(json, EdgePayload.class); }
}
