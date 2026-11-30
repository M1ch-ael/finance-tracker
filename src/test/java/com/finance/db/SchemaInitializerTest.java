package com.finance.db;

import com.finance.dao.jdbc.JdbcCategoryDao;
import com.finance.dao.jdbc.JdbcTransactionDao;
import com.finance.dao.jdbc.JdbcUserDao;
import com.finance.dto.TransactionFilter;
import com.finance.model.User;
import com.finance.security.PasswordHasher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SchemaInitializerTest {

    @TempDir
    Path tempDir;

    @Test
    void emptyDatabaseGetsSchemaAndDemoDataOnlyOnce() {
        String file = tempDir.resolve("test-db").toAbsolutePath().toString().replace('\\', '/');
        ConnectionFactory factory = new ConnectionFactory("jdbc:h2:file:" + file, "sa", "");
        SchemaInitializer initializer = new SchemaInitializer(factory);
        JdbcUserDao users = new JdbcUserDao(factory);

        initializer.init();

        User demo = users.findByUsername("demo").orElseThrow();
        assertTrue(new PasswordHasher().matches("demo123", demo.salt(), demo.passwordHash()));
        assertEquals(5, new JdbcCategoryDao(factory).findByUserId(demo.id()).size());
        assertEquals(12, new JdbcTransactionDao(factory)
                .search(TransactionFilter.forUser(demo.id())).size());

        initializer.init(); // повторный запуск на заполненной базе ничего не дублирует

        assertEquals(1, users.count());
    }
}