package com.finance.web;

import com.finance.dto.UserSession;
import com.finance.exception.MethodNotAllowedException;
import com.finance.service.BudgetService;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public class BudgetController {

    record BudgetRequest(long categoryId, String month, BigDecimal limit) { }

    private static final String BASE = "/api/budgets";

    private final BudgetService budgetService;
    private final SessionManager sessions;

    public BudgetController(BudgetService budgetService, SessionManager sessions) {
        this.budgetService = budgetService;
        this.sessions = sessions;
    }

    public void registerRoutes(WebServer server) {
        server.register(BASE, new ApiHandler(this::handle));
    }

    private void handle(HttpExchange exchange) throws IOException {
        UserSession user = sessions.require(exchange);
        List<String> path = Requests.segments(exchange, BASE);
        if (!path.isEmpty()) {
            Responses.error(exchange, 404, "Not found");
            return;
        }
        String method = exchange.getRequestMethod();
        switch (method) {
            case "GET" -> {
                YearMonth month = Params.month(Requests.query(exchange).get("month"), "month");
                Responses.json(exchange, 200, budgetService.list(user, month));
            }
            case "PUT" -> {
                BudgetRequest body = Requests.readJson(exchange, BudgetRequest.class);
                YearMonth month = Params.month(body.month(), "month");
                Responses.json(exchange, 200,
                        budgetService.setLimit(user, body.categoryId(), month, body.limit()));
            }
            default -> throw new MethodNotAllowedException("Method not allowed: " + method);
        }
    }
}