package com.finance.web;

import com.finance.dto.Page;
import com.finance.dto.TransactionFilter;
import com.finance.dto.TransactionRequest;
import com.finance.dto.TransactionSort;
import com.finance.dto.UserSession;
import com.finance.exception.MethodNotAllowedException;
import com.finance.exception.ValidationException;
import com.finance.model.Transaction;
import com.finance.model.TransactionStatus;
import com.finance.model.TransactionType;
import com.finance.service.TransactionService;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TransactionController {

    record StatusRequest(TransactionStatus status) { }

    private static final String BASE = "/api/transactions";
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_PAGE = 100_000;

    private final TransactionService transactionService;
    private final SessionManager sessions;

    public TransactionController(TransactionService transactionService, SessionManager sessions) {
        this.transactionService = transactionService;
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
                case "GET" -> search(exchange, user);
                case "POST" -> {
                    TransactionRequest body = Requests.readJson(exchange, TransactionRequest.class);
                    Responses.json(exchange, 201, transactionService.create(user, body));
                }
                default -> throw new MethodNotAllowedException("Method not allowed: " + method);
            }
        } else if (path.size() == 1) {
            long id = Params.id(path.get(0));
            switch (method) {
                case "GET" -> Responses.json(exchange, 200, transactionService.get(user, id));
                case "PUT" -> {
                    TransactionRequest body = Requests.readJson(exchange, TransactionRequest.class);
                    Responses.json(exchange, 200, transactionService.update(user, id, body));
                }
                case "DELETE" -> {
                    transactionService.delete(user, id);
                    Responses.noContent(exchange);
                }
                default -> throw new MethodNotAllowedException("Method not allowed: " + method);
            }
        } else if (path.size() == 2 && path.get(1).equals("status")) {
            Requests.requireMethod(exchange, "POST");
            long id = Params.id(path.get(0));
            StatusRequest body = Requests.readJson(exchange, StatusRequest.class);
            Responses.json(exchange, 200, transactionService.changeStatus(user, id, body.status()));
        } else {
            Responses.error(exchange, 404, "Not found");
        }
    }

    private void search(HttpExchange exchange, UserSession user) throws IOException {
        Map<String, String> q = Requests.query(exchange);
        int page = Params.intValue(q.get("page"), 1, "page");
        int size = Params.intValue(q.get("size"), DEFAULT_PAGE_SIZE, "size");
        if (page < 1 || page > MAX_PAGE) {
            throw new ValidationException("Page must be between 1 and " + MAX_PAGE);
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ValidationException("Size must be between 1 and " + MAX_PAGE_SIZE);
        }
        Long requestedUser = Params.optionalLong(q.get("userId"), "userId");
        long ownerId = requestedUser != null ? requestedUser : user.id();

        // запрашиваем на одну строку больше, чтобы узнать, есть ли следующая страница
        TransactionFilter filter = new TransactionFilter(
                ownerId,
                Params.date(q.get("from"), "from"),
                Params.date(q.get("to"), "to"),
                Params.optionalLong(q.get("categoryId"), "categoryId"),
                Params.enumValue(TransactionType.class, q.get("type"), "type"),
                Params.enumValue(TransactionStatus.class, q.get("status"), "status"),
                q.get("q"),
                Params.enumValue(TransactionSort.class, q.get("sort"), "sort"),
                size + 1,
                (page - 1) * size);

        List<Transaction> rows = transactionService.search(user, filter);
        boolean hasNext = rows.size() > size;
        List<Transaction> items = hasNext ? new ArrayList<>(rows.subList(0, size)) : rows;
        Responses.json(exchange, 200, new Page<>(items, page, size, hasNext));
    }
}