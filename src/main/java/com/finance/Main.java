package com.finance;

import com.finance.config.AppConfig;
import com.finance.dao.BudgetDao;
import com.finance.dao.CategoryDao;
import com.finance.dao.TransactionDao;
import com.finance.dao.UserDao;
import com.finance.dao.jdbc.JdbcBudgetDao;
import com.finance.dao.jdbc.JdbcCategoryDao;
import com.finance.dao.jdbc.JdbcTransactionDao;
import com.finance.dao.jdbc.JdbcUserDao;
import com.finance.db.ConnectionFactory;
import com.finance.db.SchemaInitializer;
import com.finance.security.AccessPolicy;
import com.finance.security.PasswordHasher;
import com.finance.service.AuthService;
import com.finance.service.BudgetService;
import com.finance.service.CategoryService;
import com.finance.service.TransactionService;
import com.finance.service.impl.AuthServiceImpl;
import com.finance.service.impl.BudgetServiceImpl;
import com.finance.service.impl.CategoryServiceImpl;
import com.finance.service.impl.TransactionServiceImpl;

import java.nio.file.Path;
import java.time.Clock;

public class Main {

    public static void main(String[] args) {
        AppConfig config = AppConfig.load(Path.of("config.properties"));

        ConnectionFactory connectionFactory = new ConnectionFactory(
                config.get("db.url"), config.get("db.user"), config.get("db.password"));

        new SchemaInitializer(connectionFactory).init();

        PasswordHasher hasher = new PasswordHasher();
        UserDao userDao = new JdbcUserDao(connectionFactory);
        AuthService authService = new AuthServiceImpl(userDao, hasher);
        authService.ensureDefaultAdmin(config.get("admin.username"), config.get("admin.password"));

        AccessPolicy accessPolicy = new AccessPolicy();
        CategoryDao categoryDao = new JdbcCategoryDao(connectionFactory);
        TransactionDao transactionDao = new JdbcTransactionDao(connectionFactory);
        CategoryService categoryService = new CategoryServiceImpl(categoryDao, transactionDao, accessPolicy);

        BudgetDao budgetDao = new JdbcBudgetDao(connectionFactory);
        TransactionService transactionService = new TransactionServiceImpl(
                transactionDao, categoryDao, budgetDao, accessPolicy, Clock.systemDefaultZone());
        BudgetService budgetService = new BudgetServiceImpl(budgetDao, categoryDao, accessPolicy);



    }
}