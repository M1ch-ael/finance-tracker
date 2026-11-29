package com.finance.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record Transaction(
        long id,
        long userId,
        long categoryId,
        BigDecimal amount,
        String description,
        LocalDate date,
        TransactionStatus status,
        LocalDateTime createdAt) { }