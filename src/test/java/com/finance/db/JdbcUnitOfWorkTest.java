package com.finance.db;

import com.finance.dao.jdbc.JdbcCategoryDao;
import com.finance.dao.jdbc.JdbcUserDao;
import com.finance.exception.DataAccessException;
import com.finance.model.Category;
import com.finance.model.Role;
import com.finance.model.TransactionType;
import com.finance.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class JdbcUnitOfWorkTest {

    @TempDir
    Path tempDir;

    private JdbcUnitOfWork unitOfWork;
    private JdbcUserDao userDao;
    private JdbcCategoryDao categoryDao;
    private long usersBefore;

    @BeforeEach
    void setUp() {
        String file = tempDir.resolve("test-db").toAbsolutePath().toString().replace('\\', '/');
        ConnectionFactory factory = new ConnectionFactory("jdbc:h2:file:" + file, "sa", "");
        new SchemaInitializer(factory).init(); // на пустой базе загружается демо-пользователь
        unitOfWork = new JdbcUnitOfWork(factory);
        userDao = new JdbcUserDao(factory);
        categoryDao = new JdbcCategoryDao(factory);
        usersBefore = userDao.count(); // тесты сравнивают с исходным состоянием, а не с нулём
    }

    private User newUser() {
        return new User(0, "alice", "hash", "salt", Role.USER);
    }

    @Test
    void commitsAllChangesWhenWorkSucceeds() {
        unitOfWork.run(() -> {
            User user = userDao.create(newUser());
            categoryDao.create(new Category(0, user.id(), "Food", TransactionType.EXPENSE));
        });

        long userId = userDao.findByUsername("alice").orElseThrow().id();
        assertEquals(usersBefore + 1, userDao.count());
        assertEquals(1, categoryDao.findByUserId(userId).size());
    }

    @Test
    void rollsBackEverythingWhenWorkThrows() {
        assertThrows(IllegalStateException.class, () -> unitOfWork.run(() -> {
            userDao.create(newUser());
            throw new IllegalStateException("boom");
        }));

        assertEquals(usersBefore, userDao.count());
        assertTrue(userDao.findByUsername("alice").isEmpty());
    }

    @Test
    void rollsBackFirstInsertWhenSecondOneViolatesForeignKey() {
        assertThrows(DataAccessException.class, () -> unitOfWork.run(() -> {
            userDao.create(newUser());
            // категория ссылается на несуществующего пользователя: внешний ключ не даст вставить
            categoryDao.create(new Category(0, 9999, "Ghost", TransactionType.EXPENSE));
        }));

        assertEquals(usersBefore, userDao.count());
        assertTrue(userDao.findByUsername("alice").isEmpty());
    }
}