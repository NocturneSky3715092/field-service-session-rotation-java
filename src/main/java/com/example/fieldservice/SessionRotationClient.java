package com.example.fieldservice;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class SessionRotationClient {
    private final HttpClient http;
    private final String apiKey;
    private final String baseUrl;

    public SessionRotationClient() {
        this(HttpClient.newHttpClient(), System.getenv("INFRAI_API_KEY"), "https://api.infrai.cc");
    }

    SessionRotationClient(HttpClient http, String apiKey, String baseUrl) {
        this.http = http;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
    }

    public String refresh(String refreshToken) throws IOException, InterruptedException {
        String body = "{\"refresh_token\":\"" + escape(refreshToken) + "\"}";
        // POST /v1/auth/session/refresh
        return post("/v1/auth/session/refresh", body);
    }

    public String revoke(String sessionId) throws IOException, InterruptedException {
        String body = "{\"session_id\":\"" + escape(sessionId) + "\"}";
        return post("/v1/auth/session/revoke/" + escape(sessionId), body);
    }

    private String post(String path, String body) throws IOException, InterruptedException {
        if (apiKey == null || apiKey.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
        int attempt = 0;
        while (true) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .method("POST", HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (envelope.contains("\"ok\":false")) throw new IllegalStateException(envelope);
            if (response.statusCode() == 429 && attempt < 3) {
                long retryAfter = response.headers().firstValue("Retry-After").map(Long::parseLong).orElse(0L);
                long delay = retryAfter > 0 ? retryAfter * 1000L : (1L << attempt) * 250L;
                Thread.sleep(delay);
                attempt++;
                continue;
            }
            if (response.statusCode() >= 500) throw new IOException("remote service status " + response.statusCode());
            return envelope;
        }
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
