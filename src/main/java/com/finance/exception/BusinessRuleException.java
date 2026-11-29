package com.finance.exception;

/** Нарушено правило предметной области: недопустимый переход статуса, превышен бюджет. */
public class BusinessRuleException extends AppException {
    public BusinessRuleException(String message) {
        super(message);
    }
}