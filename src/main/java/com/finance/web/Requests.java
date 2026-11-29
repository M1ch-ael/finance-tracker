package com.finance.web;

import com.finance.exception.MethodNotAllowedException;
import com.finance.exception.ValidationException;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Requests {

    private static final int MAX_BODY_BYTES = 1_048_576;

    private Requests() {
    }

    public static void requireMethod(HttpExchange exchange, String method) {
        if (!exchange.getRequestMethod().equalsIgnoreCase(method)) {
            throw new MethodNotAllowedException("Method not allowed: " + exchange.getRequestMethod());
        }
    }

    public static <T> T readJson(HttpExchange exchange, Class<T> type) throws IOException {
        byte[] bytes = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (bytes.length > MAX_BODY_BYTES) {
            throw new ValidationException("Request body is too large");
        }
        String text = new String(bytes, StandardCharsets.UTF_8);
        if (text.isBlank()) {
            throw new ValidationException("Request body is required");
        }
        try {
            T value = JsonSupport.fromJson(text, type);
            if (value == null) {
                throw new ValidationException("Request body is required");
            }
            return value;
        } catch (JsonParseException e) {
            throw new ValidationException("Invalid JSON in request body");
        }
    }

    /** Параметры строки запроса: /path?a=1&b=2 */
    public static Map<String, String> query(HttpExchange exchange) {
        Map<String, String> result = new HashMap<>();
        String raw = exchange.getRequestURI().getRawQuery();
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        try {
            for (String pair : raw.split("&")) {
                int eq = pair.indexOf('=');
                String key = eq < 0 ? pair : pair.substring(0, eq);
                String value = eq < 0 ? "" : pair.substring(eq + 1);
                result.put(URLDecoder.decode(key, StandardCharsets.UTF_8),
                        URLDecoder.decode(value, StandardCharsets.UTF_8));
            }
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid query string");
        }
        return result;
    }

    /** Части пути после базового: для /api/transactions/5/status при base=/api/transactions это ["5", "status"]. */
    public static List<String> segments(HttpExchange exchange, String base) {
        String tail = exchange.getRequestURI().getPath().substring(base.length());
        if (!tail.isEmpty() && !tail.startsWith("/")) {
            throw new ValidationException("Invalid path");
        }
        List<String> result = new ArrayList<>();
        for (String part : tail.split("/")) {
            if (!part.isEmpty()) {
                result.add(part);
            }
        }
        return result;
    }
}