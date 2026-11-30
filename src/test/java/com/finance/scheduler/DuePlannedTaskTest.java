package com.finance.scheduler;

import com.finance.dto.TransactionRequest;
import com.finance.dto.UserSession;
import com.finance.model.Category;
import com.finance.model.TransactionStatus;
import com.finance.support.TestApp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class DuePlannedTaskTest {

    private final TestApp app = new TestApp(); // при создании «сегодня» = 15 ноября
    private final Clock taskClock = Clock.fixed(Instant.parse("2026-11-25T10:00:00Z"), ZoneOffset.UTC);
    private UserSession alice;
    private Category food;

    @BeforeEach
    void setUp() {
        alice = app.auth.register("alice", "secret1");
        food = app.category(alice, "Продукты");
    }

    private long planned(String amount, String date) {
        return app.transactionService.create(alice, new TransactionRequest(
                food.id(), new BigDecimal(amount), "plan", LocalDate.parse(date))).id();
    }

    private TransactionStatus statusOf(long id) {
        return app.transactions.findById(id).orElseThrow().status();
    }

    private void runTask() {
        new DuePlannedTask(app.transactions, app.transactionService, taskClock).run();
    }

    @Test
    void plannedTransactionIsCompletedWhenItsDateHasArrived() {
        long id = planned("40", "2026-11-20");

        runTask();

        assertEquals(TransactionStatus.COMPLETED, statusOf(id));
    }

    @Test
    void plannedTransactionWithFutureDateStaysPlanned() {
        long id = planned("40", "2026-12-01");

        runTask();

        assertEquals(TransactionStatus.PLANNED, statusOf(id));
    }

    @Test
    void transactionExceedingBudgetStaysPlanned() {
        app.budgetService.setLimit(alice, food.id(), YearMonth.of(2026, 11), new BigDecimal("100"));
        long id = planned("150", "2026-11-20");

        runTask();

        assertEquals(TransactionStatus.PLANNED, statusOf(id));
    }
}