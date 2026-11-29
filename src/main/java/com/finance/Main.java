package com.finance;

import com.finance.config.AppConfig;
import com.finance.db.ConnectionFactory;
import com.finance.db.SchemaInitializer;

import java.nio.file.Path;

public class Main {

    public static void main(String[] args) {
        AppConfig config = AppConfig.load(Path.of("config.properties"));

        ConnectionFactory connectionFactory = new ConnectionFactory(
                config.get("db.url"), config.get("db.user"), config.get("db.password"));

        new SchemaInitializer(connectionFactory).init();
        // сюда позже добавим сборку DAO -> Service -> UI
    }
}