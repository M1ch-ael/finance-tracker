package com.finance.web;

import com.finance.dto.TransactionFilter;
import com.finance.dto.TransactionSort;
import com.finance.dto.UserSession;
import com.finance.model.TransactionStatus;
import com.finance.model.TransactionType;

import java.util.Map;

/** Превращает параметры адреса в TransactionFilter. Используется списком и экспортом. */
final class FilterParams {

    private FilterParams() {
    }

    static long owner(Map<String, String> q, UserSession user) {
        Long requested = Params.optionalLong(q.get("userId"), "userId");
        return requested != null ? requested : user.id();
    }

    static TransactionFilter parse(Map<String, String> q, long ownerId, int limit, int offset) {
        return new TransactionFilter(
                ownerId,
                Params.date(q.get("from"), "from"),
                Params.date(q.get("to"), "to"),
                Params.optionalLong(q.get("categoryId"), "categoryId"),
                Params.enumValue(TransactionType.class, q.get("type"), "type"),
                Params.enumValue(TransactionStatus.class, q.get("status"), "status"),
                q.get("q"),
                Params.enumValue(TransactionSort.class, q.get("sort"), "sort"),
                limit,
                offset);
    }
}