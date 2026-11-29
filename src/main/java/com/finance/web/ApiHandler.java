package com.finance.web;

import com.finance.exception.AccessDeniedException;
import com.finance.exception.AppException;
import com.finance.exception.AuthenticationException;
import com.finance.exception.BusinessRuleException;
import com.finance.exception.EntityNotFoundException;
import com.finance.exception.MethodNotAllowedException;
import com.finance.exception.ValidationException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ApiHandler implements HttpHandler {

    private static final Logger LOG = Logger.getLogger(ApiHandler.class.getName());

    private final ApiAction action;

    public ApiHandler(ApiAction action) {
        this.action = action;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            action.execute(exchange);
        } catch (AppException e) {
            int status = statusOf(e);
            if (status == 500) {
                LOG.log(Level.SEVERE, "Request failed: " + exchange.getRequestURI(), e);
                Responses.error(exchange, 500, "Internal server error");
            } else {
                Responses.error(exchange, status, e.getMessage());
            }
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Unexpected error: " + exchange.getRequestURI(), e);
            Responses.error(exchange, 500, "Internal server error");
        } finally {
            exchange.close();
        }
    }

    private static int statusOf(AppException e) {
        if (e instanceof ValidationException) {
            return 400;
        }
        if (e instanceof AuthenticationException) {
            return 401;
        }
        if (e instanceof AccessDeniedException) {
            return 403;
        }
        if (e instanceof EntityNotFoundException) {
            return 404;
        }
        if (e instanceof MethodNotAllowedException) {
            return 405;
        }
        if (e instanceof BusinessRuleException) {
            return 409;
        }
        return 500;
    }
}