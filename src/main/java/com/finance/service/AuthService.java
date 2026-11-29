package com.finance.service;

import com.finance.dto.UserSession;

public interface AuthService {

    /** Регистрация обычного пользователя (роль USER). */
    UserSession register(String username, String password);

    UserSession login(String username, String password);

    /** Создаёт администратора, только если в базе ещё нет ни одного пользователя. */
    void ensureDefaultAdmin(String username, String password);
}