package com.finance.dao;

import com.finance.model.Budget;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BudgetDao {

    Budget create(Budget budget);

    Optional<Budget> find(long userId, long categoryId, LocalDate monthStart);

    List<Budget> findByUserAndMonth(long userId, LocalDate monthStart);

    void updateLimit(long id, java.math.BigDecimal limitAmount);

    /** Как find, но блокирует строку бюджета до конца транзакции (SELECT ... FOR UPDATE). */
    Optional<Budget> findForUpdate(long userId, long categoryId, LocalDate monthStart);

    void deleteByCategory(long categoryId);

    void deleteByUser(long userId);
}