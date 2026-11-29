package com.finance.service;

import com.finance.dto.UserSession;
import com.finance.model.Budget;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public interface BudgetService {

    /** Создаёт лимит на месяц или обновляет существующий. */
    Budget setLimit(UserSession session, long categoryId, YearMonth month, BigDecimal limit);

    List<Budget> list(UserSession session, YearMonth month);
}