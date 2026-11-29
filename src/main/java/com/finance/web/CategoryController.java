package com.finance.web;

import com.finance.dto.UserSession;
import com.finance.exception.MethodNotAllowedException;
import com.finance.model.TransactionType;
import com.finance.service.CategoryService;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.List;

public class CategoryController {

    record CategoryRequest(String name, TransactionType type) { }

    private static final String BASE = "/api/categories";

    private final CategoryService categoryService;
    private final SessionManager sessions;

    public CategoryController(CategoryService categoryService, SessionManager sessions) {
        this.categoryService = categoryService;
        this.sessions = sessions;
    }

    public void registerRoutes(WebServer server) {
        server.register(BASE, new ApiHandler(this::handle));
    }

    private void handle(HttpExchange exchange) throws IOException {
        UserSession user = sessions.require(exchange);
        List<String> path = Requests.segments(exchange, BASE);
        String method = exchange.getRequestMethod();

        if (path.isEmpty()) {
            switch (method) {
                case "GET" -> Responses.json(exchange, 200, categoryService.list(user));
                case "POST" -> {
                    CategoryRequest body = Requests.readJson(exchange, CategoryRequest.class);
                    Responses.json(exchange, 201, categoryService.create(user, body.name(), body.type()));
                }
                default -> throw new MethodNotAllowedException("Method not allowed: " + method);
            }
        } else if (path.size() == 1) {
            long id = Params.id(path.get(0));
            switch (method) {
                case "PUT" -> {
                    CategoryRequest body = Requests.readJson(exchange, CategoryRequest.class);
                    Responses.json(exchange, 200, categoryService.rename(user, id, body.name()));
                }
                case "DELETE" -> {
                    categoryService.delete(user, id);
                    Responses.noContent(exchange);
                }
                default -> throw new MethodNotAllowedException("Method not allowed: " + method);
            }
        } else {
            Responses.error(exchange, 404, "Not found");
        }
    }
}