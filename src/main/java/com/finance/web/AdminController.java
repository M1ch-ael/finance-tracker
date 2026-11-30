package com.finance.web;

import com.finance.dto.UserSession;
import com.finance.service.AdminService;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.List;

public class AdminController {

    private static final String BASE = "/api/admin/users";

    private final AdminService adminService;
    private final SessionManager sessions;

    public AdminController(AdminService adminService, SessionManager sessions) {
        this.adminService = adminService;
        this.sessions = sessions;
    }

    public void registerRoutes(WebServer server) {
        server.register(BASE, new ApiHandler(this::handle));
    }

    private void handle(HttpExchange exchange) throws IOException {
        UserSession user = sessions.require(exchange);
        List<String> path = Requests.segments(exchange, BASE);

        if (path.isEmpty()) {
            Requests.requireMethod(exchange, "GET");
            Responses.json(exchange, 200, adminService.listUsers(user));
        } else if (path.size() == 1) {
            Requests.requireMethod(exchange, "DELETE");
            long id = Params.id(path.get(0));
            adminService.deleteUser(user, id);
            sessions.invalidateUser(id);
            Responses.noContent(exchange);
        } else {
            Responses.error(exchange, 404, "Not found");
        }
    }
}