package com.finance;

import com.finance.config.AppConfig;
import com.finance.config.AppLogManager;
import com.finance.config.LoggingSetup;
import com.finance.dao.AnalyticsDao;
import com.finance.dao.BudgetDao;
import com.finance.dao.CategoryDao;
import com.finance.dao.TransactionDao;
import com.finance.dao.UnitOfWork;
import com.finance.dao.UserDao;
import com.finance.dao.jdbc.JdbcAnalyticsDao;
import com.finance.dao.jdbc.JdbcBudgetDao;
import com.finance.dao.jdbc.JdbcCategoryDao;
import com.finance.dao.jdbc.JdbcTransactionDao;
import com.finance.dao.jdbc.JdbcUserDao;
import com.finance.db.ConnectionFactory;
import com.finance.db.JdbcUnitOfWork;
import com.finance.db.SchemaInitializer;
import com.finance.exception.AppException;
import com.finance.scheduler.BackgroundJobs;
import com.finance.scheduler.DuePlannedTask;
import com.finance.security.AccessPolicy;
import com.finance.security.PasswordHasher;
import com.finance.service.AdminService;
import com.finance.service.AnalyticsService;
import com.finance.service.AuthService;
import com.finance.service.BudgetService;
import com.finance.service.CategoryService;
import com.finance.service.ExportService;
import com.finance.service.TransactionService;
import com.finance.service.impl.AdminServiceImpl;
import com.finance.service.impl.AnalyticsServiceImpl;
import com.finance.service.impl.AuthServiceImpl;
import com.finance.service.impl.BudgetServiceImpl;
import com.finance.service.impl.CategoryServiceImpl;
import com.finance.service.impl.ExportServiceImpl;
import com.finance.service.impl.TransactionServiceImpl;
import com.finance.web.AdminController;
import com.finance.web.AnalyticsController;
import com.finance.web.ApiHandler;
import com.finance.web.AuthController;
import com.finance.web.BudgetController;
import com.finance.web.CategoryController;
import com.finance.web.ExportController;
import com.finance.web.Requests;
import com.finance.web.Responses;
import com.finance.web.SessionManager;
import com.finance.web.StaticHandler;
import com.finance.web.TransactionController;
import com.finance.web.WebServer;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.Logger;

public class Main {

    public static void main(String[] args) {
        // эти две строки обязаны идти первыми, до создания любого логгера
        System.setProperty("java.util.logging.manager", "com.finance.config.AppLogManager");
        LoggingSetup.init(Path.of("logs"));
        Logger log = Logger.getLogger(Main.class.getName());

        try {
            run(log);
        } catch (AppException e) {
            log.log(Level.SEVERE, "Application failed to start", e);
            System.exit(1);
        }
    }

    private static void run(Logger log) {
        AppConfig config = AppConfig.load(Path.of("config.properties"));

        ConnectionFactory connectionFactory = new ConnectionFactory(
                config.get("db.url"), config.get("db.user"), config.get("db.password"));
        new SchemaInitializer(connectionFactory).init();
        UnitOfWork unitOfWork = new JdbcUnitOfWork(connectionFactory);

        UserDao userDao = new JdbcUserDao(connectionFactory);
        CategoryDao categoryDao = new JdbcCategoryDao(connectionFactory);
        TransactionDao transactionDao = new JdbcTransactionDao(connectionFactory);
        BudgetDao budgetDao = new JdbcBudgetDao(connectionFactory);
        AnalyticsDao analyticsDao = new JdbcAnalyticsDao(connectionFactory);

        PasswordHasher hasher = new PasswordHasher();
        AccessPolicy accessPolicy = new AccessPolicy();
        Clock clock = Clock.systemDefaultZone();

        AuthService authService = new AuthServiceImpl(userDao, categoryDao, unitOfWork, hasher);
        authService.ensureDefaultAdmin(config.get("admin.username"), config.get("admin.password"));
        CategoryService categoryService = new CategoryServiceImpl(
                categoryDao, transactionDao, budgetDao, unitOfWork, accessPolicy);
        TransactionService transactionService = new TransactionServiceImpl(
                transactionDao, categoryDao, budgetDao, unitOfWork, accessPolicy, clock);
        BudgetService budgetService = new BudgetServiceImpl(budgetDao, categoryDao, accessPolicy);
        AnalyticsService analyticsService = new AnalyticsServiceImpl(analyticsDao, accessPolicy);
        ExportService exportService = new ExportServiceImpl(transactionService, categoryDao, accessPolicy);
        AdminService adminService = new AdminServiceImpl(
                userDao, categoryDao, transactionDao, budgetDao, unitOfWork, accessPolicy);

        WebServer webServer = new WebServer(config.getInt("server.port"), 8);
        SessionManager sessionManager = new SessionManager(clock);

        webServer.register("/api/health", new ApiHandler(exchange -> {
            Requests.requireMethod(exchange, "GET");
            Responses.json(exchange, 200, Map.of("status", "ok"));
        }));
        new AuthController(authService, sessionManager).registerRoutes(webServer);
        new CategoryController(categoryService, sessionManager).registerRoutes(webServer);
        new TransactionController(transactionService, sessionManager).registerRoutes(webServer);
        new BudgetController(budgetService, sessionManager).registerRoutes(webServer);
        new AnalyticsController(analyticsService, sessionManager).registerRoutes(webServer);
        new ExportController(exportService, sessionManager).registerRoutes(webServer);
        new AdminController(adminService, sessionManager).registerRoutes(webServer);
        webServer.register("/", new StaticHandler());

        BackgroundJobs jobs = new BackgroundJobs();
        jobs.every("expired-sessions", Duration.ofMinutes(10), Duration.ofMinutes(10), () -> {
            int removed = sessionManager.removeExpired();
            if (removed > 0) {
                log.info("Expired sessions removed: " + removed);
            }
        });
        jobs.every("due-planned-transactions", Duration.ZERO, Duration.ofMinutes(30),
                new DuePlannedTask(transactionDao, transactionService, clock));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutting down...");
            webServer.stop();
            jobs.stop();
            log.info("Shutdown complete");
            if (LogManager.getLogManager() instanceof AppLogManager manager) {
                manager.shutdownLogging(); // закрываем и сбрасываем логи самыми последними
            }
        }, "shutdown-hook"));

        webServer.start();
    }
}