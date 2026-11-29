package com.finance.service.impl;

import com.finance.dao.CategoryDao;
import com.finance.dto.TransactionFilter;
import com.finance.dto.UserSession;
import com.finance.exception.ValidationException;
import com.finance.model.Category;
import com.finance.model.Transaction;
import com.finance.security.AccessPolicy;
import com.finance.service.ExportService;
import com.finance.service.TransactionService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExportServiceImpl implements ExportService {

    private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final String SEPARATOR = ";";
    private static final String NEW_LINE = "\r\n";
    private static final int CHUNK_SIZE = 200;
    private static final int MAX_ROWS = 20_000;

    private final TransactionService transactionService;
    private final CategoryDao categoryDao;
    private final AccessPolicy accessPolicy;

    public ExportServiceImpl(TransactionService transactionService, CategoryDao categoryDao,
                             AccessPolicy accessPolicy) {
        this.transactionService = transactionService;
        this.categoryDao = categoryDao;
        this.accessPolicy = accessPolicy;
    }

    @Override
    public byte[] transactionsToCsv(UserSession session, TransactionFilter filter) {
        accessPolicy.requireOwnerOrAdmin(session, filter.userId());

        Map<Long, Category> categories = new HashMap<>();
        for (Category category : categoryDao.findByUserId(filter.userId())) {
            categories.put(category.id(), category);
        }

        StringBuilder csv = new StringBuilder();
        csv.append(row("Date", "Category", "Type", "Description", "Amount", "Status"));

        int offset = 0;
        int total = 0;
        while (true) {
            // выгружаем порциями: SQL фильтрует и сортирует, в памяти одновременно только одна порция
            List<Transaction> chunk = transactionService.search(session, new TransactionFilter(
                    filter.userId(), filter.from(), filter.to(), filter.categoryId(), filter.type(),
                    filter.status(), filter.keyword(), filter.sort(), CHUNK_SIZE, offset));
            for (Transaction t : chunk) {
                total++;
                if (total > MAX_ROWS) {
                    throw new ValidationException("Too many rows to export (limit " + MAX_ROWS
                            + "). Narrow the filters");
                }
                Category category = categories.get(t.categoryId());
                csv.append(row(
                        t.date().toString(),
                        category != null ? category.name() : "",
                        category != null ? category.type().name() : "",
                        t.description(),
                        formatAmount(t.amount()),
                        t.status().name()));
            }
            if (chunk.size() < CHUNK_SIZE) {
                break;
            }
            offset += CHUNK_SIZE;
        }

        byte[] body = csv.toString().getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[UTF8_BOM.length + body.length];
        System.arraycopy(UTF8_BOM, 0, result, 0, UTF8_BOM.length);
        System.arraycopy(body, 0, result, UTF8_BOM.length, body.length);
        return result;
    }

    /** Русский Excel ожидает десятичную запятую. */
    private static String formatAmount(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    private static String row(String... cells) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                line.append(SEPARATOR);
            }
            line.append(escape(cells[i]));
        }
        return line.append(NEW_LINE).toString();
    }

    private static String escape(String value) {
        String text = value == null ? "" : value;
        // защита от CSV-инъекции: ячейка, начинающаяся с =, +, -, @, Excel выполнит как формулу
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        if (text.contains(SEPARATOR) || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            text = "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}