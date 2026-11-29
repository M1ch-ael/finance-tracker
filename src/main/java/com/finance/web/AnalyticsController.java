package com.finance.web;

import com.finance.dto.CategoryTotal;
import com.finance.dto.MonthTotal;
import com.finance.dto.PeriodSummary;
import com.finance.dto.UserSession;
import com.finance.model.TransactionType;
import com.finance.service.AnalyticsService;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.time.Year;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsController {

    private static final String BASE = "/api/analytics";

    private final AnalyticsService analyticsService;
    private final SessionManager sessions;

    public AnalyticsController(AnalyticsService analyticsService, SessionManager sessions) {
        this.analyticsService = analyticsService;
        this.sessions = sessions;
    }

    public void registerRoutes(WebServer server) {
        server.register(BASE, new ApiHandler(this::handle));
    }

    private void handle(HttpExchange exchange) throws IOException {
        UserSession user = sessions.require(exchange);
        Requests.requireMethod(exchange, "GET");
        List<String> path = Requests.segments(exchange, BASE);
        if (path.size() != 1) {
            Responses.error(exchange, 404, "Not found");
            return;
        }
        Map<String, String> q = Requests.query(exchange);
        Long requested = Params.optionalLong(q.get("userId"), "userId");
        long ownerId = requested != null ? requested : user.id();

        switch (path.get(0)) {
            case "summary" -> summary(exchange, user, ownerId, q);
            case "categories" -> categories(exchange, user, ownerId, q);
            case "dynamics" -> dynamics(exchange, user, ownerId, q);
            default -> Responses.error(exchange, 404, "Not found");
        }
    }

    private void summary(HttpExchange exchange, UserSession user, long ownerId,
                         Map<String, String> q) throws IOException {
        YearMonth month = monthOrNow(q);
        PeriodSummary s = analyticsService.monthSummary(user, ownerId, month);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("month", month.toString());
        body.put("income", s.income());
        body.put("expense", s.expense());
        body.put("balance", s.balance());
        Responses.json(exchange, 200, body);
    }

    private void categories(HttpExchange exchange, UserSession user, long ownerId,
                            Map<String, String> q) throws IOException {
        TransactionType type = Params.enumValue(TransactionType.class, q.get("type"), "type");
        if (type == null) {
            type = TransactionType.EXPENSE;
        }
        List<CategoryTotal> totals = analyticsService.totalsByCategory(user, ownerId, monthOrNow(q), type);
        Responses.json(exchange, 200, totals);
    }

    private void dynamics(HttpExchange exchange, UserSession user, long ownerId,
                          Map<String, String> q) throws IOException {
        int year = Params.intValue(q.get("year"), Year.now().getValue(), "year");
        List<Map<String, Object>> body = new ArrayList<>();
        for (MonthTotal m : analyticsService.yearDynamics(user, ownerId, year)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("month", m.month());
            row.put("income", m.income());
            row.put("expense", m.expense());
            row.put("balance", m.balance());
            body.add(row);
        }
        Responses.json(exchange, 200, body);
    }

    private YearMonth monthOrNow(Map<String, String> q) {
        YearMonth month = Params.month(q.get("month"), "month");
        return month != null ? month : YearMonth.now();
    }
}