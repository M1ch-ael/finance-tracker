package com.finance.db;

import com.finance.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

public class SchemaInitializer {

    private static final Logger LOG = Logger.getLogger(SchemaInitializer.class.getName());

    private final ConnectionFactory connectionFactory;

    public SchemaInitializer(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public void init() {
        String script = readResource("/schema.sql");
        try (Connection connection = connectionFactory.getConnection();
             Statement statement = connection.createStatement()) {
            for (String sql : script.split(";")) {
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
            LOG.info("Database schema is ready");
        } catch (SQLException e) {
            throw new DataAccessException("Cannot initialize database schema", e);
        }
    }

    private String readResource(String name) {
        try (InputStream in = SchemaInitializer.class.getResourceAsStream(name)) {
            if (in == null) {
                throw new DataAccessException("Resource not found: " + name, null);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataAccessException("Cannot read resource: " + name, e);
        }
    }
}