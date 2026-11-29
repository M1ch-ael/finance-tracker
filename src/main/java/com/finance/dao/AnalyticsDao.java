package com.finance.dao;

import com.finance.dto.CategoryTotal;
import com.finance.dto.MonthTotal;
import com.finance.dto.PeriodSummary;
import com.finance.model.TransactionType;

import java.time.LocalDate;
import java.util.List;

public interface AnalyticsDao {

    /** Доходы и расходы за период (включительно). Считаются только проведённые транзакции. */
    PeriodSummary summary(long userId, LocalDate from, LocalDate to);

    /** Итоги по категориям заданного типа, от большей суммы к меньшей. */
    List<CategoryTotal> totalsByCategory(long userId, LocalDate from, LocalDate to, TransactionType type);

    /** Итоги по месяцам. В результате только те месяцы, где были операции. */
    List<MonthTotal> totalsByMonth(long userId, LocalDate from, LocalDate to);
}