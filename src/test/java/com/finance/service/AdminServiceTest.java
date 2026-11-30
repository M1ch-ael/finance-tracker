package com.finance.service;

import com.finance.dto.TransactionFilter;
import com.finance.dto.TransactionRequest;
import com.finance.dto.UserSession;
import com.finance.exception.AccessDeniedException;
import com.finance.exception.BusinessRuleException;
import com.finance.model.Category;
import com.finance.model.Role;
import com.finance.model.User;
import com.finance.support.TestApp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

class AdminServiceTest {

    private final TestApp app = new TestApp();
    private UserSession admin;
    private UserSession alice;

    @BeforeEach
    void setUp() {
        User adminUser = app.users.create(new User(0, "admin", "hash", "salt", Role.ADMIN));
        admin = new UserSession(adminUser.id(), "admin", Role.ADMIN);
        alice = app.auth.register("alice", "secret1");
    }

    @Test
    void regularUserCannotListUsers() {
        assertThrows(AccessDeniedException.class, () -> app.adminService.listUsers(alice));
    }

    @Test
    void adminCannotDeleteOwnAccount() {
        assertThrows(BusinessRuleException.class, () -> app.adminService.deleteUser(admin, admin.id()));
    }

    @Test
    void deletingUserRemovesAllHisData() {
        Category food = app.category(alice, "Продукты");
        app.budgetService.setLimit(alice, food.id(), YearMonth.of(2026, 11), new BigDecimal("100"));
        app.transactionService.create(alice,
                new TransactionRequest(food.id(), new BigDecimal("10"), "x", LocalDate.of(2026, 11, 10)));

        app.adminService.deleteUser(admin, alice.id());

        assertTrue(app.users.findById(alice.id()).isEmpty());
        assertTrue(app.categories.findByUserId(alice.id()).isEmpty());
        assertTrue(app.transactions.search(TransactionFilter.forUser(alice.id())).isEmpty());
        assertTrue(app.budgets.findByUserAndMonth(alice.id(), LocalDate.of(2026, 11, 1)).isEmpty());
    }
}