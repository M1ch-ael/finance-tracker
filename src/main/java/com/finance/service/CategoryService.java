package com.finance.service;

import com.finance.dto.UserSession;
import com.finance.model.Category;
import com.finance.model.TransactionType;

import java.util.List;

public interface CategoryService {

    Category create(UserSession session, String name, TransactionType type);

    /** Категории самого пользователя из сессии. */
    List<Category> list(UserSession session);

    Category rename(UserSession session, long categoryId, String newName);

    void delete(UserSession session, long categoryId);
}