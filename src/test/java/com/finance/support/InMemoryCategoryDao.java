package com.finance.support;

import com.finance.dao.CategoryDao;
import com.finance.exception.EntityNotFoundException;
import com.finance.model.Category;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryCategoryDao implements CategoryDao {

    private final Map<Long, Category> items = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    @Override
    public Category create(Category category) {
        Category saved = new Category(ids.incrementAndGet(), category.userId(),
                category.name(), category.type());
        items.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<Category> findById(long id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public List<Category> findByUserId(long userId) {
        return items.values().stream().filter(c -> c.userId() == userId).toList();
    }

    @Override
    public void update(Category category) {
        if (!items.containsKey(category.id())) {
            throw new EntityNotFoundException("Category", category.id());
        }
        items.put(category.id(), category);
    }

    @Override
    public void delete(long id) {
        if (items.remove(id) == null) {
            throw new EntityNotFoundException("Category", id);
        }
    }

    @Override
    public void deleteByUser(long userId) {
        items.values().removeIf(c -> c.userId() == userId);
    }
}