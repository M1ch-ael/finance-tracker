package com.finance.web;

import com.finance.dto.UserSession;
import com.finance.service.AuthService;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

public class AuthController {

    record Credentials(String username, String password) { }

    private final AuthService authService;
    private final SessionManager sessions;

    public AuthController(AuthService authService, SessionManager sessions) {
        this.authService = authService;
        this.sessions = sessions;
    }

    public void registerRoutes(WebServer server) {
        server.register("/api/auth/register", new ApiHandler(this::handleRegister));
        server.register("/api/auth/login", new ApiHandler(this::handleLogin));
        server.register("/api/auth/logout", new ApiHandler(this::handleLogout));
        server.register("/api/auth/me", new ApiHandler(this::handleMe));
    }

    private void handleRegister(HttpExchange exchange) throws IOException {
        Requests.requireMethod(exchange, "POST");
        Credentials credentials = Requests.readJson(exchange, Credentials.class);
        UserSession user = authService.register(credentials.username(), credentials.password());
        Responses.json(exchange, 201, user);
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        Requests.requireMethod(exchange, "POST");
        Credentials credentials = Requests.readJson(exchange, Credentials.class);
        UserSession user = authService.login(credentials.username(), credentials.password());
        sessions.start(exchange, user);
        Responses.json(exchange, 200, user);
    }

    private void handleLogout(HttpExchange exchange) throws IOException {
        Requests.requireMethod(exchange, "POST");
        sessions.end(exchange);
        Responses.noContent(exchange);
    }

    private void handleMe(HttpExchange exchange) throws IOException {
        Requests.requireMethod(exchange, "GET");
        Responses.json(exchange, 200, sessions.require(exchange));
    }
}