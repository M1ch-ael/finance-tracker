package com.finance.service.impl;

import com.finance.dao.UserDao;
import com.finance.dto.UserSession;
import com.finance.exception.AuthenticationException;
import com.finance.exception.ValidationException;
import com.finance.model.Role;
import com.finance.model.User;
import com.finance.security.PasswordHasher;
import com.finance.service.AuthService;

import java.util.Optional;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public class AuthServiceImpl implements AuthService {

    private static final Logger LOG = Logger.getLogger(AuthServiceImpl.class.getName());
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_]{3,30}$");
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final UserDao userDao;
    private final PasswordHasher hasher;

    public AuthServiceImpl(UserDao userDao, PasswordHasher hasher) {
        this.userDao = userDao;
        this.hasher = hasher;
    }

    @Override
    public UserSession register(String username, String password) {
        return createUser(username, password, Role.USER);
    }

    @Override
    public UserSession login(String username, String password) {
        if (username == null || password == null) {
            throw new AuthenticationException("Invalid username or password");
        }
        Optional<User> found = userDao.findByUsername(username.trim());
        // одно и то же сообщение для "нет такого пользователя" и "неверный пароль"
        if (found.isEmpty()
                || !hasher.matches(password, found.get().salt(), found.get().passwordHash())) {
            throw new AuthenticationException("Invalid username or password");
        }
        User user = found.get();
        LOG.info("User logged in: " + user.username());
        return toSession(user);
    }

    @Override
    public void ensureDefaultAdmin(String username, String password) {
        if (userDao.count() == 0) {
            createUser(username, password, Role.ADMIN);
            LOG.info("Default admin created: " + username);
        }
    }

    private UserSession createUser(String username, String password, Role role) {
        validate(username, password);
        String name = username.trim();
        if (userDao.findByUsername(name).isPresent()) {
            throw new ValidationException("Username is already taken: " + name);
        }
        String salt = hasher.generateSalt();
        String hash = hasher.hash(password, salt);
        User created = userDao.create(new User(0, name, hash, salt, role));
        return toSession(created);
    }

    private void validate(String username, String password) {
        if (username == null || !USERNAME.matcher(username.trim()).matches()) {
            throw new ValidationException(
                    "Username must be 3-30 characters: latin letters, digits or underscore");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
    }

    private UserSession toSession(User user) {
        return new UserSession(user.id(), user.username(), user.role());
    }
}