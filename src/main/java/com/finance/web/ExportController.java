package com.finance.web;

import com.finance.dto.UserSession;
import com.finance.service.ExportService;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;

public class ExportController {

    private static final String PATH = "/api/export/transactions.csv";

    private final ExportService exportService;
    private final SessionManager sessions;

    public ExportController(ExportService exportService, SessionManager sessions) {
        this.exportService = exportService;
        this.sessions = sessions;
    }

    public void registerRoutes(WebServer server) {
        server.register(PATH, new ApiHandler(this::handle));
    }

    private void handle(HttpExchange exchange) throws IOException {
        UserSession user = sessions.require(exchange);
        Requests.requireMethod(exchange, "GET");
        Map<String, String> q = Requests.query(exchange);
        byte[] csv = exportService.transactionsToCsv(user,
                FilterParams.parse(q, FilterParams.owner(q, user), 1, 0));

        exchange.getResponseHeaders().set("Content-Type", "text/csv; charset=utf-8");
        exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"transactions.csv\"");
        exchange.sendResponseHeaders(200, csv.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(csv);
        }
    }
}