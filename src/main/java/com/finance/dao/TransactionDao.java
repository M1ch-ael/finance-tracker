package com.finance.dao;

import com.finance.dto.TransactionFilter;
import com.finance.model.Transaction;
import com.finance.model.TransactionStatus;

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
}