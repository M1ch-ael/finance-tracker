package com.finance.ui;

import com.finance.service.AnalyticsService;
import com.finance.service.AuthService;
import com.finance.service.BudgetService;
import com.finance.service.CategoryService;
import com.finance.service.TransactionService;

public record AppServices(
        AuthService auth,
        CategoryService categories,
        TransactionService transactions,
        BudgetService budgets,
        AnalyticsService analytics) { }