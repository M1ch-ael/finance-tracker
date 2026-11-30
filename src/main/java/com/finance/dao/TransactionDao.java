package com.finance.dao;

import com.finance.dto.TransactionFilter;
import com.finance.model.Transaction;
import com.finance.model.TransactionStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TransactionDao {

    Transaction create(Transaction transaction);

    Optional<Transaction> findById(long id);

    List<Transaction> search(TransactionFilter filter);

    /** Меняет сумму, описание, дату и категорию. Статус и владелец не меняются. */
    void update(Transaction transaction);

    void updateStatus(long id, TransactionStatus status);

    void delete(long id);

    /** Сумма транзакций пользователя по категории и статусу за период (включительно). 0, если нет записей. */
    BigDecimal sumAmount(long userId, long categoryId, TransactionStatus status, LocalDate from, LocalDate to);

    void deleteByUser(long userId);

    /** Запланированные транзакции, дата которых уже наступила (включая сегодня). */
    List<Transaction> findDuePlanned(LocalDate today);
}