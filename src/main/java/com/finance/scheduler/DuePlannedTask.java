package com.finance.scheduler;

import com.finance.dao.TransactionDao;
import com.finance.dto.UserSession;
import com.finance.exception.BusinessRuleException;
import com.finance.model.Role;
import com.finance.model.Transaction;
import com.finance.model.TransactionStatus;
import com.finance.service.TransactionService;

import java.time.Clock;
import java.time.LocalDate;
import java.util.logging.Logger;

/** Автоматически проводит запланированные транзакции, когда наступает их дата. */
public class DuePlannedTask implements Runnable {

    private static final Logger LOG = Logger.getLogger(DuePlannedTask.class.getName());

    private final TransactionDao transactionDao;
    private final TransactionService transactionService;
    private final Clock clock;

    public DuePlannedTask(TransactionDao transactionDao, TransactionService transactionService, Clock clock) {
        this.transactionDao = transactionDao;
        this.transactionService = transactionService;
        this.clock = clock;
    }

    @Override
    public void run() {
        int completed = 0;
        for (Transaction transaction : transactionDao.findDuePlanned(LocalDate.now(clock))) {
            // действуем от имени владельца: все правила сервиса (статусы, бюджет) применяются как обычно
            UserSession owner = new UserSession(transaction.userId(), "scheduler", Role.USER);
            try {
                transactionService.changeStatus(owner, transaction.id(), TransactionStatus.COMPLETED);
                completed++;
            } catch (BusinessRuleException e) {
                LOG.warning("Planned transaction " + transaction.id() + " was not completed: " + e.getMessage());
            }
        }
        if (completed > 0) {
            LOG.info("Planned transactions completed automatically: " + completed);
        }
    }
}