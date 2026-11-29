package com.finance.service;

import com.finance.dto.TransactionFilter;
import com.finance.dto.UserSession;

public interface ExportService {

    /** CSV с транзакциями по фильтру: UTF-8 с BOM, разделитель ';'. */
    byte[] transactionsToCsv(UserSession session, TransactionFilter filter);
}