package com.finance.support;

import com.finance.dao.BudgetDao;
import com.finance.exception.EntityNotFoundException;
import com.finance.model.Budget;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryBudgetDao implements BudgetDao {

    private final Map<Long, Budget> items = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public Budget create(Budget b) {
        Budget saved = new Budget(ids.incrementAndGet(), b.userId(), b.categoryId(),
                b.monthStart(), b.limitAmount());
        items.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<Budget> find(long userId, long categoryId, LocalDate monthStart) {
        return items.values().stream()
                .filter(b -> b.userId() == userId && b.categoryId() == categoryId
                        && b.monthStart().equals(monthStart))
                .findFirst();
    }

    @Override
    public Optional<Budget> findForUpdate(long userId, long categoryId, LocalDate monthStart) {
        return find(userId, categoryId, monthStart); // блокировок в памяти нет
    }

    @Override
    public List<Budget> findByUserAndMonth(long userId, LocalDate monthStart) {
        return items.values().stream()
                .filter(b -> b.userId() == userId && b.monthStart().equals(monthStart))
                .toList();
    }

    @Override
    public void updateLimit(long id, BigDecimal limitAmount) {
        Budget old = items.get(id);
        if (old == null) {
            throw new EntityNotFoundException("Budget", id);
        }
        items.put(id, new Budget(old.id(), old.userId(), old.categoryId(),
                old.monthStart(), limitAmount));
    }

    @Override
    public void deleteByCategory(long categoryId) {
        items.values().removeIf(b -> b.categoryId() == categoryId);
    }

    @Override
    public void deleteByUser(long userId) {
        items.values().removeIf(b -> b.userId() == userId);
    }
}