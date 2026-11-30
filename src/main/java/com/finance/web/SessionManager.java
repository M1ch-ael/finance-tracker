package com.finance.web;

import com.finance.dto.UserSession;
import com.finance.exception.AuthenticationException;
import com.sun.net.httpserver.HttpExchange;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Серверные сессии. Хранилище потокобезопасное: запросы обрабатываются в разных потоках. */
public class SessionManager {

    private static final String COOKIE_NAME = "FT_SESSION";
    private static final Duration TTL = Duration.ofHours(8);
    private static final int TOKEN_BYTES = 32;

    private record Entry(UserSession user, Instant expiresAt) { }

    private final Map<String, Entry> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final Clock clock;

    public SessionManager(Clock clock) {
        this.clock = clock;
    }

    /** Создаёт сессию и кладёт cookie в ответ. Вызывать до отправки заголовков ответа. */
    public void start(HttpExchange exchange, UserSession user) {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, new Entry(user, clock.instant().plus(TTL)));
        exchange.getResponseHeaders().add("Set-Cookie", COOKIE_NAME + "=" + token
                + "; Path=/; HttpOnly; SameSite=Strict; Max-Age=" + TTL.toSeconds());
    }

    /** Возвращает вошедшего пользователя или бросает AuthenticationException. */
    public UserSession require(HttpExchange exchange) {
        String token = readToken(exchange);
        Entry entry = token == null ? null : sessions.get(token);
        if (entry == null) {
            throw new AuthenticationException("Authentication required");
        }
        if (clock.instant().isAfter(entry.expiresAt())) {
            sessions.remove(token);
            throw new AuthenticationException("Session expired, please sign in again");
        }
        return entry.user();
    }

    public void end(HttpExchange exchange) {
        String token = readToken(exchange);
        if (token != null) {
            sessions.remove(token);
        }
        exchange.getResponseHeaders().add("Set-Cookie",
                COOKIE_NAME + "=; Path=/; HttpOnly; SameSite=Strict; Max-Age=0");
    }

    /** Удаляет истёкшие сессии. Позже будем вызывать по расписанию. */
    public int removeExpired() {
        Instant now = clock.instant();
        int before = sessions.size();
        sessions.values().removeIf(entry -> now.isAfter(entry.expiresAt()));
        return before - sessions.size();
    }

    private String readToken(HttpExchange exchange) {
        List<String> headers = exchange.getRequestHeaders().get("Cookie");
        if (headers == null) {
            return null;
        }
        for (String header : headers) {
            for (String part : header.split(";")) {
                String cookie = part.trim();
                int eq = cookie.indexOf('=');
                if (eq > 0 && cookie.substring(0, eq).equals(COOKIE_NAME)) {
                    return cookie.substring(eq + 1);
                }
            }
        }
        return null;
    }

    /** Завершает все сессии пользователя, например при его удалении. */
    public void invalidateUser(long userId) {
        sessions.values().removeIf(entry -> entry.user().id() == userId);
    }
}