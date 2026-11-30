package com.finance.service;

import com.finance.dto.TransactionRequest;
import com.finance.dto.UserSession;
import com.finance.exception.AccessDeniedException;
import com.finance.exception.BusinessRuleException;
import com.finance.exception.ValidationException;
import com.finance.model.Category;
import com.finance.model.Transaction;
import com.finance.model.TransactionStatus;
import com.finance.support.TestApp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

class TransactionServiceTest {

    private final TestApp app = new TestApp(); // «сегодня» = 2026-11-15
    private UserSession alice;
    private Category food;

    @BeforeEach
    void setUp() {
        alice = app.auth.register("alice", "secret1");
        food = app.category(alice, "Продукты");
    }

    private TransactionRequest request(Category category, String amount, String date) {
        return new TransactionRequest(category.id(), new BigDecimal(amount), "test", LocalDate.parse(date));
    }

    @Test
    void pastDateTransactionIsCompleted() {
        Transaction t = app.transactionService.create(alice, request(food, "10", "2026-11-10"));

        assertEquals(TransactionStatus.COMPLETED, t.status());
    }

    @Test
    void futureDateTransactionIsPlanned() {
        Transaction t = app.transactionService.create(alice, request(food, "10", "2026-11-20"));

        assertEquals(TransactionStatus.PLANNED, t.status());
    }

    @Test
    void zeroAndNegativeAmountsAreRejected() {
        assertThrows(ValidationException.class,
                () -> app.transactionService.create(alice, request(food, "0", "2026-11-10")));
        assertThrows(ValidationException.class,
                () -> app.transactionService.create(alice, request(food, "-5", "2026-11-10")));
    }

    @Test
    void amountWithMoreThanTwoDecimalPlacesIsRejected() {
        assertThrows(ValidationException.class,
                () -> app.transactionService.create(alice, request(food, "10.123", "2026-11-10")));
    }

    @Test
    void userCannotUseCategoryOfAnotherUser() {
        UserSession bob = app.auth.register("bob", "secret2");

        assertThrows(AccessDeniedException.class,
                () -> app.transactionService.create(bob, request(food, "10", "2026-11-10")));
    }

    @Test
    void userCannotReadTransactionOfAnotherUser() {
        Transaction t = app.transactionService.create(alice, request(food, "10", "2026-11-10"));
        UserSession bob = app.auth.register("bob", "secret2");

        assertThrows(AccessDeniedException.class, () -> app.transactionService.get(bob, t.id()));
    }

    @Test
    void expenseThatExceedsMonthlyBudgetIsRejected() {
        app.budgetService.setLimit(alice, food.id(), YearMonth.of(2026, 11), new BigDecimal("100"));
        app.transactionService.create(alice, request(food, "60", "2026-11-10"));

        assertThrows(BusinessRuleException.class,
                () -> app.transactionService.create(alice, request(food, "50", "2026-11-11")));
    }

    @Test
    void completingPlannedExpenseChecksBudgetAndCancelledCannotBeCompleted() {
        app.budgetService.setLimit(alice, food.id(), YearMonth.of(2026, 11), new BigDecimal("100"));
        Transaction planned = app.transactionService.create(alice, request(food, "150", "2026-11-20"));

        // 150 больше лимита 100: проводить нельзя
        assertThrows(BusinessRuleException.class,
                () -> app.transactionService.changeStatus(alice, planned.id(), TransactionStatus.COMPLETED));

        // отмена допустима, а из отменённой дороги назад нет
        app.transactionService.changeStatus(alice, planned.id(), TransactionStatus.CANCELLED);
        assertThrows(BusinessRuleException.class,
                () -> app.transactionService.changeStatus(alice, planned.id(), TransactionStatus.COMPLETED));
    }
}