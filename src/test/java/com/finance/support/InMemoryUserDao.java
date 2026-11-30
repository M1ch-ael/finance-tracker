package com.finance.support;

import com.finance.dao.UserDao;
import com.finance.dto.UserSummary;
import com.finance.exception.EntityNotFoundException;
import com.finance.model.User;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryUserDao implements UserDao {

    private final Map<Long, User> items = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public User create(User user) {
        User saved = new User(ids.incrementAndGet(), user.username(), user.passwordHash(),
                user.salt(), user.role());
        items.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<User> findById(long id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return items.values().stream().filter(u -> u.username().equals(username)).findFirst();
    }

    @Override
    public long count() {
        return items.size();
    }

    @Override
    public void delete(long id) {
        if (items.remove(id) == null) {
            throw new EntityNotFoundException("User", id);
        }
    }

    @Override
    public List<UserSummary> findAllWithTransactionCount() {
        return items.values().stream()
                .map(u -> new UserSummary(u.id(), u.username(), u.role(), 0))
                .toList();
    }
}