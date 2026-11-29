package com.finance.service.impl;

import com.finance.dao.CategoryDao;
import com.finance.dao.TransactionDao;
import com.finance.dto.TransactionFilter;
import com.finance.dto.TransactionRequest;
import com.finance.dto.UserSession;
import com.finance.exception.AccessDeniedException;
import com.finance.exception.EntityNotFoundException;
import com.finance.exception.ValidationException;
import com.finance.model.Category;
import com.finance.model.Transaction;
import com.finance.model.TransactionStatus;
import com.finance.security.AccessPolicy;
import com.finance.service.TransactionService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public class TransactionServiceImpl implements TransactionService {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");
    private static final LocalDate MIN_DATE = LocalDate.of(2000, 1, 1);
    private static final int MAX_DESCRIPTION_LENGTH = 255;
    private static final int MAX_KEYWORD_LENGTH = 100;
    private static final int MAX_PAGE_SIZE = 200;

    private final TransactionDao transactionDao;
    private final CategoryDao categoryDao;
    private final AccessPolicy accessPolicy;
    private final Clock clock;

    public TransactionServiceImpl(TransactionDao transactionDao, CategoryDao categoryDao,
                                  AccessPolicy accessPolicy, Clock clock) {
        this.transactionDao = transactionDao;
        this.categoryDao = categoryDao;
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
        // дата в будущем: транзакция запланирована, иначе уже проведена
        TransactionStatus status = request.date().isAfter(LocalDate.now(clock))
                ? TransactionStatus.PLANNED
                : TransactionStatus.COMPLETED;
        return transactionDao.create(new Transaction(0, session.id(), category.id(),
                request.amount(), cleanDescription(request.description()), request.date(), status, null));
    }

    @Override
    public Transaction get(UserSession session, long id) {
        Transaction transaction = load(id);
        accessPolicy.requireOwnerOrAdmin(session, transaction.userId());
        return transaction;
    }

    @Override
    public List<Transaction> search(UserSession session, TransactionFilter filter) {
        accessPolicy.requireOwnerOrAdmin(session, filter.userId());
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
        Transaction existing = load(id);
        accessPolicy.requireOwnerOrAdmin(session, existing.userId());
        if (existing.status() == TransactionStatus.CANCELLED) {
            throw new ValidationException("Cancelled transaction cannot be edited");
        }
        validate(request);
        Category category = loadCategory(request.categoryId());
        if (category.userId() != existing.userId()) {
            throw new AccessDeniedException("Category belongs to another user");
        }
        Transaction updated = new Transaction(existing.id(), existing.userId(), category.id(),
                request.amount(), cleanDescription(request.description()), request.date(),
                existing.status(), existing.createdAt());
        transactionDao.update(updated);
        return updated;
    }

    @Override
    public void delete(UserSession session, long id) {
        Transaction existing = load(id);
        accessPolicy.requireOwnerOrAdmin(session, existing.userId());
        transactionDao.delete(id);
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