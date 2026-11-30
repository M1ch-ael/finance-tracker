package com.finance;

import com.finance.config.AppConfig;
import com.finance.config.LoggingSetup;
import com.finance.dao.*;
import com.finance.dao.jdbc.*;
import com.finance.db.ConnectionFactory;
import com.finance.db.JdbcUnitOfWork;
import com.finance.db.SchemaInitializer;
import com.finance.security.AccessPolicy;
import com.finance.security.PasswordHasher;
import com.finance.service.*;
import com.finance.service.impl.*;
import com.finance.web.*;

import java.nio.file.Path;
import java.time.Clock;
import java.util.Map;

public class Main {

    public static void main(String[] args) {
        System.setProperty("java.util.logging.manager", "com.finance.config.AppLogManager");
        LoggingSetup.init(Path.of("logs"));

        AppConfig config = AppConfig.load(Path.of("config.properties"));

        ConnectionFactory connectionFactory = new ConnectionFactory(
                config.get("db.url"), config.get("db.user"), config.get("db.password"));

        new SchemaInitializer(connectionFactory).init();

        UnitOfWork unitOfWork = new JdbcUnitOfWork(connectionFactory);

        PasswordHasher hasher = new PasswordHasher();
        UserDao userDao = new JdbcUserDao(connectionFactory);
        CategoryDao categoryDao = new JdbcCategoryDao(connectionFactory);
        TransactionDao transactionDao = new JdbcTransactionDao(connectionFactory);
        BudgetDao budgetDao = new JdbcBudgetDao(connectionFactory);
        AnalyticsDao analyticsDao = new JdbcAnalyticsDao(connectionFactory);

        AuthService authService = new AuthServiceImpl(userDao, categoryDao, unitOfWork, hasher);
        authService.ensureDefaultAdmin(config.get("admin.username"), config.get("admin.password"));

        AccessPolicy accessPolicy = new AccessPolicy();

        CategoryService categoryService = new CategoryServiceImpl(
                categoryDao, transactionDao, budgetDao, unitOfWork, accessPolicy);


        TransactionService transactionService = new TransactionServiceImpl(
                transactionDao, categoryDao, budgetDao, unitOfWork, accessPolicy, Clock.systemDefaultZone());
        BudgetService budgetService = new BudgetServiceImpl(budgetDao, categoryDao, accessPolicy);


        AnalyticsService analyticsService = new AnalyticsServiceImpl(analyticsDao, accessPolicy);

        AdminService adminService = new AdminServiceImpl(
                userDao, categoryDao, transactionDao, budgetDao, unitOfWork, accessPolicy);

        ExportService exportService = new ExportServiceImpl(transactionService, categoryDao, accessPolicy);

        WebServer webServer = new WebServer(config.getInt("server.port"), 8);

        webServer.register("/api/health", new ApiHandler(exchange -> {
            Requests.requireMethod(exchange, "GET");
            Responses.json(exchange, 200, Map.of("status", "ok"));
        }));
        webServer.register("/", new StaticHandler());

        SessionManager sessionManager = new SessionManager(Clock.systemDefaultZone());
        new AuthController(authService, sessionManager).registerRoutes(webServer);

        new CategoryController(categoryService, sessionManager).registerRoutes(webServer);
        new TransactionController(transactionService, sessionManager).registerRoutes(webServer);
        new BudgetController(budgetService, sessionManager).registerRoutes(webServer);
        new AnalyticsController(analyticsService, sessionManager).registerRoutes(webServer);
        new ExportController(exportService, sessionManager).registerRoutes(webServer);
        new AdminController(adminService, sessionManager).registerRoutes(webServer);

        Runtime.getRuntime().addShutdownHook(new Thread(webServer::stop, "shutdown-hook"));
        webServer.start();



    }
}