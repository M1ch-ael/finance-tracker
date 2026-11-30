package com.finance.db;

import com.finance.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

public class SchemaInitializer {

    private static final Logger LOG = Logger.getLogger(SchemaInitializer.class.getName());

    private final ConnectionFactory connectionFactory;

    public SchemaInitializer(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    /** Создаёт таблицы, если их нет, а на пустой базе ещё и загружает тестовые данные. */
    public void init() {
        try (Connection connection = connectionFactory.getConnection();
             Statement statement = connection.createStatement()) {
            runScript(statement, readResource("/schema.sql"));
            LOG.info("Database schema is ready");
            if (isEmpty(statement)) {
                loadInitialData(connection, statement);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot initialize database", e);
        }
    }

    private boolean isEmpty(Statement statement) throws SQLException {
        try (ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM users")) {
            rs.next();
            return rs.getLong(1) == 0;
        }
    }

    /** Тестовые данные загружаются одной транзакцией: либо все, либо никакие. */
    private void loadInitialData(Connection connection, Statement statement) throws SQLException {
        String script = readResource("/data.sql");
        connection.setAutoCommit(false);
        try {
            runScript(statement, script);
            connection.commit();
            LOG.info("Initial test data loaded");
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private void runScript(Statement statement, String script) throws SQLException {
        for (String sql : script.split(";")) {
            if (!sql.isBlank()) {
                statement.execute(sql);
            }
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