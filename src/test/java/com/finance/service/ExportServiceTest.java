package com.finance.service;

import com.finance.dto.TransactionFilter;
import com.finance.dto.TransactionRequest;
import com.finance.dto.UserSession;
import com.finance.model.Category;
import com.finance.support.TestApp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ExportServiceTest {

    private final TestApp app = new TestApp();
    private UserSession alice;
    private Category food;

    @BeforeEach
    void setUp() {
        alice = app.auth.register("alice", "secret1");
        food = app.category(alice, "Продукты");
    }

    private void add(String description, String amount) {
        app.transactionService.create(alice, new TransactionRequest(
                food.id(), new BigDecimal(amount), description, LocalDate.of(2026, 11, 10)));
    }

    private byte[] export() {
        return app.exportService.transactionsToCsv(alice, TransactionFilter.forUser(alice.id()));
    }

    @Test
    void csvHasBomSemicolonsAndDecimalComma() {
        add("Pizza", "99.9");

        byte[] bytes = export();

        assertEquals((byte) 0xEF, bytes[0]);
        assertEquals((byte) 0xBB, bytes[1]);
        assertEquals((byte) 0xBF, bytes[2]);
        String text = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(text.contains("Date;Category;Type;Description;Amount;Status"));
        assertTrue(text.contains("2026-11-10;Продукты;EXPENSE;Pizza;99,90;COMPLETED"));
    }

    @Test
    void csvEscapesFormulasSeparatorsAndQuotes() {
        add("=1+1", "10");
        add("a;b \"c\"", "20");

        String text = new String(export(), StandardCharsets.UTF_8);

        assertTrue(text.contains(";'=1+1;"));
        assertTrue(text.contains(";\"a;b \"\"c\"\"\";"));
    }
}