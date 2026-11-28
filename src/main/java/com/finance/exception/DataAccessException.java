package com.finance.exception;

/** Обёртка над SQLException: слои выше не знают про java.sql. */
public class DataAccessException extends AppException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}