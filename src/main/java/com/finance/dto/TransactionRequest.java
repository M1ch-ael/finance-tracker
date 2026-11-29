package com.finance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Данные, которые вводит пользователь при создании или правке транзакции. */
public record TransactionRequest(long categoryId, BigDecimal amount, String description, LocalDate date) { }