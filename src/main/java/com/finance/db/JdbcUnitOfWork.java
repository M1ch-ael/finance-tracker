package com.finance.db;

import com.finance.dao.UnitOfWork;
import com.finance.exception.DataAccessException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public class JdbcUnitOfWork implements UnitOfWork {

    private static final Logger LOG = Logger.getLogger(JdbcUnitOfWork.class.getName());

    private final ConnectionFactory connectionFactory;

    public JdbcUnitOfWork(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public <T> T execute(Supplier<T> work) {
        if (connectionFactory.isBound()) {
            return work.get(); // вложенный вызов: присоединяемся к внешней транзакции
        }
        Connection connection = connectionFactory.open();
        try {
            connection.setAutoCommit(false);
            connectionFactory.bind(connection);
            T result = work.get();
            connection.commit();
            return result;
        } catch (SQLException e) {
            rollback(connection);
            throw new DataAccessException("Transaction failed and was rolled back", e);
        } catch (RuntimeException e) {
            rollback(connection);
            throw e;
        } finally {
            connectionFactory.unbind();
            release(connection);
        }
    }

    private void rollback(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Rollback failed", e);
        }
    }

    private void release(Connection connection) {
        try {
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Cannot restore autoCommit", e);
        }
        try {
            connection.close();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Cannot close connection", e);
        }
    }
}