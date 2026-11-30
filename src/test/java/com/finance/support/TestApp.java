package com.finance.support;

import com.finance.dao.UnitOfWork;
import com.finance.dto.UserSession;
import com.finance.model.Category;
import com.finance.security.AccessPolicy;
import com.finance.security.PasswordHasher;
import com.finance.service.AdminService;
import com.finance.service.AuthService;
import com.finance.service.BudgetService;
import com.finance.service.CategoryService;
import com.finance.service.ExportService;
import com.finance.service.TransactionService;
import com.finance.service.impl.AdminServiceImpl;
import com.finance.service.impl.AuthServiceImpl;
import com.finance.service.impl.BudgetServiceImpl;
import com.finance.service.impl.CategoryServiceImpl;
import com.finance.service.impl.ExportServiceImpl;
import com.finance.service.impl.TransactionServiceImpl;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

public final class TestApp {

    public final InMemoryUserDao users = new InMemoryUserDao();
    public final InMemoryCategoryDao categories = new InMemoryCategoryDao();
    public final InMemoryTransactionDao transactions = new InMemoryTransactionDao();
    public final InMemoryBudgetDao budgets = new InMemoryBudgetDao();

    /** «Сегодня» в тестах всегда 15 ноября 2026: результат не зависит от реальной даты. */
    public final Clock clock = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneOffset.UTC);

    private final UnitOfWork unitOfWork = new SimpleUnitOfWork();
    private final AccessPolicy accessPolicy = new AccessPolicy();

    public final AuthService auth =
            new AuthServiceImpl(users, categories, unitOfWork, new PasswordHasher());
    public final CategoryService categoryService =
            new CategoryServiceImpl(categories, transactions, budgets, unitOfWork, accessPolicy);
    public final TransactionService transactionService =
            new TransactionServiceImpl(transactions, categories, budgets, unitOfWork, accessPolicy, clock);
    public final BudgetService budgetService =
            new BudgetServiceImpl(budgets, categories, accessPolicy);
    public final AdminService adminService =
            new AdminServiceImpl(users, categories, transactions, budgets, unitOfWork, accessPolicy);
    public final ExportService exportService =
            new ExportServiceImpl(transactionService, categories, accessPolicy);

    /** Находит категорию пользователя по имени (после регистрации у каждого есть 5 стартовых). */
    public Category category(UserSession session, String name) {
        return categories.findByUserId(session.id()).stream()
                .filter(c -> c.name().equals(name))
                .findFirst()
                .orElseThrow();
    }
}