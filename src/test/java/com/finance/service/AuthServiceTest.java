package com.finance.service;

import com.finance.dto.UserSession;
import com.finance.exception.AuthenticationException;
import com.finance.exception.ValidationException;
import com.finance.model.Role;
import com.finance.model.User;
import com.finance.support.TestApp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    private final TestApp app = new TestApp();

    @Test
    void registerStoresHashNotPasswordAndCreatesDefaultCategories() {
        UserSession session = app.auth.register("alice", "secret1");

        User stored = app.users.findById(session.id()).orElseThrow();
        assertNotEquals("secret1", stored.passwordHash());
        assertEquals(Role.USER, session.role());
        assertEquals(5, app.categories.findByUserId(session.id()).size());
    }

    @Test
    void registerRejectsDuplicateUsername() {
        app.auth.register("alice", "secret1");

        assertThrows(ValidationException.class, () -> app.auth.register("alice", "another1"));
    }

    @Test
    void loginSucceedsWithCorrectPassword() {
        UserSession registered = app.auth.register("alice", "secret1");

        UserSession logged = app.auth.login("alice", "secret1");

        assertEquals(registered.id(), logged.id());
    }

    @Test
    void loginFailsWithWrongPassword() {
        app.auth.register("alice", "secret1");

        assertThrows(AuthenticationException.class, () -> app.auth.login("alice", "wrong"));
    }

    @Test
    void defaultAdminIsCreatedOnlyOnce() {
        app.auth.ensureDefaultAdmin("admin", "admin123");
        app.auth.ensureDefaultAdmin("admin", "admin123");

        assertEquals(1, app.users.count());
    }
}