package com.finance.db;

import com.finance.exception.DataAccessException;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConnectionFactory {

    private final String url;
    private final String user;
    private final String password;

    /** Соединение текущего потока, пока выполняется единица работы. Поле объекта, не static. */
    private final ThreadLocal<Connection> bound = new ThreadLocal<>();

    public ConnectionFactory(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /** Вне транзакции: новое соединение. Внутри транзакции: соединение транзакции, которое нельзя закрыть. */
    public Connection getConnection() {
        Connection active = bound.get();
        return active != null ? ignoreClose(active) : open();
    }

    Connection open() {
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new DataAccessException("Cannot open database connection", e);
        }
    }

    void bind(Connection connection) {
        bound.set(connection);
    }

    void unbind() {
        bound.remove();
    }

    boolean isBound() {
        return bound.get() != null;
    }

    /** Обёртка, у которой close() ничего не делает: соединение закроет тот, кто его открыл. */
    private static Connection ignoreClose(Connection real) {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("close")) {
                        return null;
                    }
                    try {
                        return method.invoke(real, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }
}