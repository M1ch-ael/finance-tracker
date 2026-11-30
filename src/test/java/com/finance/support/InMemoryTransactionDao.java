package com.finance.support;

import com.finance.dao.TransactionDao;
import com.finance.dto.TransactionFilter;
import com.finance.exception.EntityNotFoundException;
import com.finance.model.Transaction;
import com.finance.model.TransactionStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Реализует только те критерии фильтра, которые нужны сервисам в тестах. */
public class InMemoryTransactionDao implements TransactionDao {

    private final Map<Long, Transaction> items = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public Transaction create(Transaction t) {
        Transaction saved = new Transaction(ids.incrementAndGet(), t.userId(), t.categoryId(),
                t.amount(), t.description(), t.date(), t.status(), t.createdAt());
        items.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<Transaction> findById(long id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public List<Transaction> search(TransactionFilter f) {
        return items.values().stream()
                .filter(t -> t.userId() == f.userId())
                .filter(t -> f.from() == null || !t.date().isBefore(f.from()))
                .filter(t -> f.to() == null || !t.date().isAfter(f.to()))
                .filter(t -> f.categoryId() == null || t.categoryId() == f.categoryId())
                .filter(t -> f.status() == null || t.status() == f.status())
                .filter(t -> f.keyword() == null || f.keyword().isBlank()
                        || t.description().toLowerCase().contains(f.keyword().trim().toLowerCase()))
                .sorted((a, b) -> {
                    int byDate = b.date().compareTo(a.date());
                    return byDate != 0 ? byDate : Long.compare(b.id(), a.id());
                })
                .skip(f.offset())
                .limit(f.limit())
                .toList();
    }

    @Override
    public void update(Transaction t) {
        Transaction old = items.get(t.id());
        if (old == null) {
            throw new EntityNotFoundException("Transaction", t.id());
        }
        items.put(t.id(), t);
    }

    @Override
    public void updateStatus(long id, TransactionStatus status) {
        Transaction old = items.get(id);
        if (old == null) {
            throw new EntityNotFoundException("Transaction", id);
        }
        items.put(id, new Transaction(old.id(), old.userId(), old.categoryId(), old.amount(),
                old.description(), old.date(), status, old.createdAt()));
    }

    @Override
    public void delete(long id) {
        if (items.remove(id) == null) {
            throw new EntityNotFoundException("Transaction", id);
        }
    }

    @Override
    public BigDecimal sumAmount(long userId, long categoryId, TransactionStatus status,
                                LocalDate from, LocalDate to) {
        return items.values().stream()
                .filter(t -> t.userId() == userId && t.categoryId() == categoryId
                        && t.status() == status
                        && !t.date().isBefore(from) && !t.date().isAfter(to))
                .map(Transaction::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public void deleteByUser(long userId) {
        items.values().removeIf(t -> t.userId() == userId);
    }

    @Override
    public List<Transaction> findDuePlanned(LocalDate today) {
        return items.values().stream()
                .filter(t -> t.status() == TransactionStatus.PLANNED && !t.date().isAfter(today))
                .toList();
    }
}