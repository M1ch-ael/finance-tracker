package com.finance.exception;

/** Некорректные входные данные пользователя. */
public class ValidationException extends AppException {
    public ValidationException(String message) {
        super(message);
    }
}