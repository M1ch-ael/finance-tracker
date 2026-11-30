package com.finance.service.impl;

import com.finance.dao.BudgetDao;
import com.finance.dao.CategoryDao;
import com.finance.dao.TransactionDao;
import com.finance.dao.UnitOfWork;
import com.finance.dto.TransactionFilter;
import com.finance.dto.TransactionRequest;
import com.finance.dto.UserSession;
import com.finance.exception.AccessDeniedException;
import com.finance.exception.BusinessRuleException;
import com.finance.exception.EntityNotFoundException;
import com.finance.exception.ValidationException;
import com.finance.model.Budget;
import com.finance.model.Category;
import com.finance.model.Transaction;
import com.finance.model.TransactionStatus;
import com.finance.model.TransactionType;
import com.finance.security.AccessPolicy;
import com.finance.service.TransactionService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class TransactionServiceImpl implements TransactionService {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");
    private static final LocalDate MIN_DATE = LocalDate.of(2000, 1, 1);
    private static final int MAX_DESCRIPTION_LENGTH = 255;
    private static final int MAX_KEYWORD_LENGTH = 100;
    private static final int MAX_PAGE_SIZE = 200;

    private final TransactionDao transactionDao;
    private final CategoryDao categoryDao;
    private final BudgetDao budgetDao;
    private final UnitOfWork unitOfWork;
    private final AccessPolicy accessPolicy;
    private final Clock clock;
    private final UserLocks userLocks = new UserLocks();

    public TransactionServiceImpl(TransactionDao transactionDao, CategoryDao categoryDao,
                                  BudgetDao budgetDao, UnitOfWork unitOfWork,
                                  AccessPolicy accessPolicy, Clock clock) {
        this.transactionDao = transactionDao;
        this.categoryDao = categoryDao;
        this.budgetDao = budgetDao;
        this.unitOfWork = unitOfWork;
        this.accessPolicy = accessPolicy;
        this.clock = clock;
    }

    @Override
    public Transaction create(UserSession session, TransactionRequest request) {
        validate(request);
        Category category = loadCategory(request.categoryId());
        if (category.userId() != session.id()) {
            throw new AccessDeniedException("Category belongs to another user");
        }
        TransactionStatus status = request.date().isAfter(LocalDate.now(clock))
                ? TransactionStatus.PLANNED
                : TransactionStatus.COMPLETED;
        Transaction draft = new Transaction(0, session.id(), category.id(), request.amount(),
                cleanDescription(request.description()), request.date(), status, null);

        return atomically(session.id(), () -> {
            if (status == TransactionStatus.COMPLETED) {
                checkBudget(session.id(), category, request.date(), request.amount(), null);
            }
            return transactionDao.create(draft);
        });
    }

    @Override
    public Transaction get(UserSession session, long id) {
        Transaction transaction = load(id);
        accessPolicy.requireOwner(session, transaction.userId());
        return transaction;
    }

    @Override
    public List<Transaction> search(UserSession session, TransactionFilter filter) {
        accessPolicy.requireOwner(session, filter.userId());
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new ValidationException("Start date must not be after end date");
        }
        if (filter.limit() > MAX_PAGE_SIZE) {
            throw new ValidationException("Page size must be at most " + MAX_PAGE_SIZE);
        }
        if (filter.keyword() != null && filter.keyword().length() > MAX_KEYWORD_LENGTH) {
            throw new ValidationException("Search text is too long");
        }
        return transactionDao.search(filter);
    }

    @Override
    public Transaction update(UserSession session, long id, TransactionRequest request) {
        validate(request);
        Transaction owned = load(id);
        accessPolicy.requireOwner(session, owned.userId());
        Category category = loadCategory(request.categoryId());
        if (category.userId() != session.id()) {
            throw new AccessDeniedException("Category belongs to another user");
        }

        return atomically(session.id(), () -> {
            Transaction existing = load(id); // перечитываем под блокировкой: статус мог измениться
            if (existing.status() == TransactionStatus.CANCELLED) {
                throw new BusinessRuleException("Cancelled transaction cannot be edited");
            }
            if (existing.status() == TransactionStatus.COMPLETED) {
                checkBudget(existing.userId(), category, request.date(), request.amount(), existing);
            }
            Transaction updated = new Transaction(existing.id(), existing.userId(), category.id(),
                    request.amount(), cleanDescription(request.description()), request.date(),
                    existing.status(), existing.createdAt());
            transactionDao.update(updated);
            return updated;
        });
    }

    @Override
    public Transaction changeStatus(UserSession session, long id, TransactionStatus target) {
        if (target == null) {
            throw new ValidationException("Target status is required");
        }
        Transaction owned = load(id);
        accessPolicy.requireOwner(session, owned.userId());

        return atomically(session.id(), () -> {
            Transaction existing = load(id);
            if (!existing.status().canTransitionTo(target)) {
                throw new BusinessRuleException(
                        "Cannot change status from " + existing.status() + " to " + target);
            }
            if (target == TransactionStatus.COMPLETED) {
                Category category = loadCategory(existing.categoryId());
                checkBudget(existing.userId(), category, existing.date(), existing.amount(), null);
            }
            transactionDao.updateStatus(id, target);
            return new Transaction(existing.id(), existing.userId(), existing.categoryId(),
                    existing.amount(), existing.description(), existing.date(), target,
                    existing.createdAt());
        });
    }

    @Override
    public void delete(UserSession session, long id) {
        Transaction existing = load(id);
        accessPolicy.requireOwner(session, existing.userId());
        transactionDao.delete(id);
    }

    /**
     * Замок потока снаружи, транзакция БД внутри: замок снимается только после commit,
     * поэтому следующий запрос уже видит записанные данные.
     */
    private <T> T atomically(long userId, Supplier<T> work) {
        return userLocks.withLock(userId, () -> unitOfWork.execute(work));
    }

    /**
     * Проверяет, что проведение расхода не превысит месячный лимит категории.
     * Строка бюджета блокируется (FOR UPDATE) до конца транзакции.
     * replaced - старая версия редактируемой транзакции: её сумма не считается дважды.
     */
    private void checkBudget(long userId, Category category, LocalDate date,
                             BigDecimal newAmount, Transaction replaced) {
        if (category.type() != TransactionType.EXPENSE) {
            return;
        }
        LocalDate monthStart = date.withDayOfMonth(1);
        Optional<Budget> budget = budgetDao.findForUpdate(userId, category.id(), monthStart);
        if (budget.isEmpty()) {
            return;
        }
        LocalDate monthEnd = monthStart.plusMonths(1).minusDays(1);
        BigDecimal spent = transactionDao.sumAmount(
                userId, category.id(), TransactionStatus.COMPLETED, monthStart, monthEnd);
        if (replaced != null
                && replaced.status() == TransactionStatus.COMPLETED
                && replaced.categoryId() == category.id()
                && !replaced.date().isBefore(monthStart)
                && !replaced.date().isAfter(monthEnd)) {
            spent = spent.subtract(replaced.amount());
        }
        BigDecimal limit = budget.get().limitAmount();
        if (spent.add(newAmount).compareTo(limit) > 0) {
            throw new BusinessRuleException("Budget exceeded for '" + category.name() + "': limit "
                    + limit + ", already spent " + spent + ", remaining " + limit.subtract(spent));
        }
    }

    private Transaction load(long id) {
        return transactionDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Transaction", id));
    }

    private Category loadCategory(long id) {
        return categoryDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Category", id));
    }

    private void validate(TransactionRequest request) {
        if (request == null) {
            throw new ValidationException("Transaction data is required");
        }
        BigDecimal amount = request.amount();
        if (amount == null) {
            throw new ValidationException("Amount is required");
        }
        if (amount.signum() <= 0) {
            throw new ValidationException("Amount must be greater than zero");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Amount must have at most 2 decimal places");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new ValidationException("Amount is too large");
        }
        LocalDate date = request.date();
        if (date == null) {
            throw new ValidationException("Date is required");
        }
        if (date.isBefore(MIN_DATE) || date.isAfter(LocalDate.now(clock).plusYears(1))) {
            throw new ValidationException("Date is out of allowed range");
        }
        if (request.description() != null && request.description().length() > MAX_DESCRIPTION_LENGTH) {
            throw new ValidationException("Description must be at most " + MAX_DESCRIPTION_LENGTH + " characters");
        }
    }

    private String cleanDescription(String description) {
        return description == null ? "" : description.trim();
    }
}