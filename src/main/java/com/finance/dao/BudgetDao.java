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
}