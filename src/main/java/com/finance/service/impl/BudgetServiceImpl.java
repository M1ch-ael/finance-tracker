package com.finance.service.impl;

import com.finance.dao.BudgetDao;
import com.finance.dao.CategoryDao;
import com.finance.dto.UserSession;
import com.finance.exception.EntityNotFoundException;
import com.finance.exception.ValidationException;
import com.finance.model.Budget;
import com.finance.model.Category;
import com.finance.model.TransactionType;
import com.finance.security.AccessPolicy;
import com.finance.service.BudgetService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public class BudgetServiceImpl implements BudgetService {

    private static final BigDecimal MAX_LIMIT = new BigDecimal("1000000000");

    private final BudgetDao budgetDao;
    private final CategoryDao categoryDao;
    private final AccessPolicy accessPolicy;

    public BudgetServiceImpl(BudgetDao budgetDao, CategoryDao categoryDao, AccessPolicy accessPolicy) {
        this.budgetDao = budgetDao;
        this.categoryDao = categoryDao;
        this.accessPolicy = accessPolicy;
    }

    @Override
    public Budget setLimit(UserSession session, long categoryId, YearMonth month, BigDecimal limit) {
        if (month == null) {
            throw new ValidationException("Month is required");
        }
        if (limit == null || limit.signum() <= 0) {
            throw new ValidationException("Limit must be greater than zero");
        }
        if (limit.stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Limit must have at most 2 decimal places");
        }
        if (limit.compareTo(MAX_LIMIT) > 0) {
            throw new ValidationException("Limit is too large");
        }
        Category category = categoryDao.findById(categoryId)
                .orElseThrow(() -> new EntityNotFoundException("Category", categoryId));
        accessPolicy.requireOwnerOrAdmin(session, category.userId());
        if (category.type() != TransactionType.EXPENSE) {
            throw new ValidationException("Budget can be set only for expense categories");
        }
        LocalDate monthStart = month.atDay(1);
        Optional<Budget> existing = budgetDao.find(category.userId(), categoryId, monthStart);
        if (existing.isPresent()) {
            budgetDao.updateLimit(existing.get().id(), limit);
            return new Budget(existing.get().id(), category.userId(), categoryId, monthStart, limit);
        }
        return budgetDao.create(new Budget(0, category.userId(), categoryId, monthStart, limit));
    }

    @Override
    public List<Budget> list(UserSession session, YearMonth month) {
        if (month == null) {
            throw new ValidationException("Month is required");
        }
        return budgetDao.findByUserAndMonth(session.id(), month.atDay(1));
    }
}