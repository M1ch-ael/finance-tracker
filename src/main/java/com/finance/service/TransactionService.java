package com.finance.service;

import com.finance.dto.TransactionFilter;
import com.finance.dto.TransactionRequest;
import com.finance.dto.UserSession;
import com.finance.model.Transaction;
import com.finance.model.TransactionStatus;

import java.util.List;

public interface TransactionService {

    Transaction create(UserSession session, TransactionRequest request);

    Transaction get(UserSession session, long id);

    List<Transaction> search(UserSession session, TransactionFilter filter);

    Transaction update(UserSession session, long id, TransactionRequest request);

    void delete(UserSession session, long id);

    Transaction changeStatus(UserSession session, long id, TransactionStatus target);
}