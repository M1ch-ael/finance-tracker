package com.finance.service.impl;

import com.finance.dao.BudgetDao;
import com.finance.dao.CategoryDao;
import com.finance.dao.TransactionDao;
import com.finance.dao.UnitOfWork;
import com.finance.dto.TransactionFilter;
import com.finance.dto.UserSession;
import com.finance.exception.EntityNotFoundException;
import com.finance.exception.ValidationException;
import com.finance.model.Category;
import com.finance.model.TransactionType;
import com.finance.security.AccessPolicy;
import com.finance.service.CategoryService;

import java.util.List;

public class CategoryServiceImpl implements CategoryService {

    private static final int MAX_NAME_LENGTH = 50;

    private final CategoryDao categoryDao;
    private final TransactionDao transactionDao;
    private final BudgetDao budgetDao;
    private final UnitOfWork unitOfWork;
    private final AccessPolicy accessPolicy;

    public CategoryServiceImpl(CategoryDao categoryDao, TransactionDao transactionDao,
                               BudgetDao budgetDao, UnitOfWork unitOfWork, AccessPolicy accessPolicy) {
        this.categoryDao = categoryDao;
        this.transactionDao = transactionDao;
        this.budgetDao = budgetDao;
        this.unitOfWork = unitOfWork;
        this.accessPolicy = accessPolicy;
    }

    @Override
    public Category create(UserSession session, String name, TransactionType type) {
        String cleanName = validateName(name);
        if (type == null) {
            throw new ValidationException("Category type is required");
        }
        ensureUnique(session.id(), cleanName, type, -1);
        return categoryDao.create(new Category(0, session.id(), cleanName, type));
    }

    @Override
    public List<Category> list(UserSession session) {
        return categoryDao.findByUserId(session.id());
    }

    @Override
    public Category rename(UserSession session, long categoryId, String newName) {
        Category category = load(categoryId);
        accessPolicy.requireOwner(session, category.userId());
        String cleanName = validateName(newName);
        ensureUnique(category.userId(), cleanName, category.type(), category.id());
        Category updated = new Category(category.id(), category.userId(), cleanName, category.type());
        categoryDao.update(updated);
        return updated;
    }

    @Override
    public void delete(UserSession session, long categoryId) {
        Category category = load(categoryId);
        accessPolicy.requireOwner(session, category.userId());
        unitOfWork.run(() -> {
            boolean hasTransactions = !transactionDao.search(new TransactionFilter(
                    category.userId(), null, null, category.id(), null, null, null, null, 1, 0)).isEmpty();
            if (hasTransactions) {
                throw new ValidationException("Cannot delete category '" + category.name()
                        + "': it has transactions");
            }
            budgetDao.deleteByCategory(categoryId);
            categoryDao.delete(categoryId);
        });
    }

    private Category load(long id) {
        return categoryDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Category", id));
    }

    private String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Category name must not be empty");
        }
        String clean = name.trim();
        if (clean.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("Category name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        return clean;
    }

    private void ensureUnique(long userId, String name, TransactionType type, long ignoreId) {
        boolean duplicate = categoryDao.findByUserId(userId).stream()
                .anyMatch(c -> c.id() != ignoreId && c.type() == type && c.name().equalsIgnoreCase(name));
        if (duplicate) {
            throw new ValidationException("Category already exists: " + name);
        }
    }
}