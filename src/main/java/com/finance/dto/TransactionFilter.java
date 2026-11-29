package com.finance.dto;

import com.finance.model.TransactionStatus;
import com.finance.model.TransactionType;

import java.time.LocalDate;

/** Критерии поиска. Любое поле, кроме userId, может быть null: тогда критерий не применяется. */
public record TransactionFilter(
        long userId,
        LocalDate from,
        LocalDate to,
        Long categoryId,
        TransactionType type,
        TransactionStatus status,
        String keyword,
        TransactionSort sort,
        int limit,
        int offset) {

    public TransactionFilter {
        if (sort == null) {
            sort = TransactionSort.DATE_DESC;
        }
        if (limit <= 0) {
            limit = 50;
        }
        if (offset < 0) {
            offset = 0;
        }
    }

    public static TransactionFilter forUser(long userId) {
        return new TransactionFilter(userId, null, null, null, null, null, null, null, 50, 0);
    }
}