package com.finance.ui;

import com.finance.exception.AccessDeniedException;
import com.finance.exception.AuthenticationException;
import com.finance.exception.BusinessRuleException;
import com.finance.exception.EntityNotFoundException;
import com.finance.exception.ValidationException;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Без состояния: только превращает исключение в понятное окно с сообщением. */
public final class ErrorHandler {

    private static final Logger LOG = Logger.getLogger(ErrorHandler.class.getName());

    private ErrorHandler() {
    }

    public static void show(Component parent, Throwable error) {
        String message;
        if (error instanceof ValidationException
                || error instanceof BusinessRuleException
                || error instanceof AuthenticationException
                || error instanceof AccessDeniedException
                || error instanceof EntityNotFoundException) {
            message = error.getMessage();
        } else {
            LOG.log(Level.SEVERE, "Unexpected error", error);
            message = "Internal error. Details are written to the log.";
        }
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}