package com.finance.service;

import com.finance.dto.TransactionRequest;
import com.finance.dto.UserSession;
import com.finance.exception.ValidationException;
import com.finance.model.Category;
import com.finance.support.TestApp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

class CategoryServiceTest {

    private final TestApp app = new TestApp();
    private UserSession alice;
    private Category food;

    @BeforeEach
    void setUp() {
        alice = app.auth.register("alice", "secret1");
        food = app.category(alice, "Продукты");
    }

    @Test
    void categoryWithTransactionsCannotBeDeleted() {
        app.transactionService.create(alice,
                new TransactionRequest(food.id(), new BigDecimal("10"), "x", LocalDate.of(2026, 11, 10)));

        assertThrows(ValidationException.class, () -> app.categoryService.delete(alice, food.id()));
        assertTrue(app.categories.findById(food.id()).isPresent());
    }

    @Test
    void deletingCategoryAlsoRemovesItsBudgets() {
        app.budgetService.setLimit(alice, food.id(), YearMonth.of(2026, 11), new BigDecimal("100"));

        app.categoryService.delete(alice, food.id());

        assertTrue(app.categories.findById(food.id()).isEmpty());
        assertTrue(app.budgets.find(alice.id(), food.id(), LocalDate.of(2026, 11, 1)).isEmpty());
    }
}