package com.finance;

import com.finance.config.AppConfig;
import com.finance.dao.UserDao;
import com.finance.dao.jdbc.JdbcUserDao;
import com.finance.db.ConnectionFactory;
import com.finance.db.SchemaInitializer;
import com.finance.security.PasswordHasher;
import com.finance.service.AuthService;
import com.finance.service.impl.AuthServiceImpl;

import java.nio.file.Path;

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






    }
}