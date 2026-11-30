package com.finance.dao;

import com.finance.model.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryDao {

    /** Сохраняет категорию и возвращает её же, но уже с id из базы. */
    Category create(Category category);

    Optional<Category> findById(long id);

    List<Category> findByUserId(long userId);

    void update(Category category);

    void delete(long id);

    void deleteByUser(long userId);
}