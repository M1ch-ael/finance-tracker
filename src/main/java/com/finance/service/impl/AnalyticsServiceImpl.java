package com.finance.service.impl;

import com.finance.dao.AnalyticsDao;
import com.finance.dto.CategoryTotal;
import com.finance.dto.MonthTotal;
import com.finance.dto.PeriodSummary;
import com.finance.dto.UserSession;
import com.finance.exception.ValidationException;
import com.finance.model.TransactionType;
import com.finance.security.AccessPolicy;
import com.finance.service.AnalyticsService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsServiceImpl implements AnalyticsService {

    private static final int MIN_YEAR = 2000;
    private static final int MAX_YEAR = 2100;
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final AnalyticsDao analyticsDao;
    private final AccessPolicy accessPolicy;

    public AnalyticsServiceImpl(AnalyticsDao analyticsDao, AccessPolicy accessPolicy) {
        this.analyticsDao = analyticsDao;
        this.accessPolicy = accessPolicy;
    }

    @Override
    public PeriodSummary monthSummary(UserSession session, long userId, YearMonth month) {
        accessPolicy.requireOwnerOrAdmin(session, userId);
        requireMonth(month);
        return analyticsDao.summary(userId, month.atDay(1), month.atEndOfMonth());
    }

    @Override
    public List<CategoryTotal> totalsByCategory(UserSession session, long userId, YearMonth month,
                                                TransactionType type) {
        accessPolicy.requireOwnerOrAdmin(session, userId);
        requireMonth(month);
        if (type == null) {
            throw new ValidationException("Type is required");
        }
        return analyticsDao.totalsByCategory(userId, month.atDay(1), month.atEndOfMonth(), type);
    }

    @Override
    public List<MonthTotal> yearDynamics(UserSession session, long userId, int year) {
        accessPolicy.requireOwnerOrAdmin(session, userId);
        if (year < MIN_YEAR || year > MAX_YEAR) {
            throw new ValidationException("Year must be between " + MIN_YEAR + " and " + MAX_YEAR);
        }
        Map<Integer, MonthTotal> byMonth = new HashMap<>();
        for (MonthTotal total : analyticsDao.totalsByMonth(
                userId, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))) {
            byMonth.put(total.month(), total);
        }
        List<MonthTotal> result = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            result.add(byMonth.getOrDefault(month, new MonthTotal(month, ZERO, ZERO)));
        }
        return result;
    }

    private void requireMonth(YearMonth month) {
        if (month == null) {
            throw new ValidationException("Month is required");
        }
    }
}