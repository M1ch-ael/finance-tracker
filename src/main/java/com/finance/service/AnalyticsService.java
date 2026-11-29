package com.finance.service;

import com.finance.dto.CategoryTotal;
import com.finance.dto.MonthTotal;
import com.finance.dto.PeriodSummary;
import com.finance.dto.UserSession;
import com.finance.model.TransactionType;

import java.time.YearMonth;
import java.util.List;

public interface AnalyticsService {

    PeriodSummary monthSummary(UserSession session, long userId, YearMonth month);

    List<CategoryTotal> totalsByCategory(UserSession session, long userId, YearMonth month,
                                         TransactionType type);

    /** Всегда 12 элементов: месяцы без операций заполняются нулями. */
    List<MonthTotal> yearDynamics(UserSession session, long userId, int year);
}