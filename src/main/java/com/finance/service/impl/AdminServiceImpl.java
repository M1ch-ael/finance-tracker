package com.finance.service.impl;

import com.finance.dao.BudgetDao;
import com.finance.dao.CategoryDao;
import com.finance.dao.TransactionDao;
import com.finance.dao.UnitOfWork;
import com.finance.dao.UserDao;
import com.finance.dto.UserSession;
import com.finance.dto.UserSummary;
import com.finance.exception.BusinessRuleException;
import com.finance.exception.EntityNotFoundException;
import com.finance.model.User;
import com.finance.security.AccessPolicy;
import com.finance.service.AdminService;

import java.util.List;
import java.util.logging.Logger;

public class AdminServiceImpl implements AdminService {

    private static final Logger LOG = Logger.getLogger(AdminServiceImpl.class.getName());

    private final UserDao userDao;
    private final CategoryDao categoryDao;
    private final TransactionDao transactionDao;
    private final BudgetDao budgetDao;
    private final UnitOfWork unitOfWork;
    private final AccessPolicy accessPolicy;

    public AdminServiceImpl(UserDao userDao, CategoryDao categoryDao, TransactionDao transactionDao,
                            BudgetDao budgetDao, UnitOfWork unitOfWork, AccessPolicy accessPolicy) {
        this.userDao = userDao;
        this.categoryDao = categoryDao;
        this.transactionDao = transactionDao;
        this.budgetDao = budgetDao;
        this.unitOfWork = unitOfWork;
        this.accessPolicy = accessPolicy;
    }

    @Override
    public List<UserSummary> listUsers(UserSession session) {
        accessPolicy.requireAdmin(session);
        return userDao.findAllWithTransactionCount();
    }

    @Override
    public void deleteUser(UserSession session, long userId) {
        accessPolicy.requireAdmin(session);
        if (session.id() == userId) {
            throw new BusinessRuleException("You cannot delete your own account");
        }
        User target = userDao.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));

        // порядок важен: сначала зависимые таблицы, потом родительские (внешние ключи)
        unitOfWork.run(() -> {
            transactionDao.deleteByUser(userId);
            budgetDao.deleteByUser(userId);
            categoryDao.deleteByUser(userId);
            userDao.delete(userId);
        });
        LOG.info("User '" + target.username() + "' deleted by " + session.username());
    }
}