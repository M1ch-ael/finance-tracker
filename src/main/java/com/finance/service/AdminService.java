package com.finance.service;

import com.finance.dto.UserSession;
import com.finance.dto.UserSummary;

import java.util.List;

public interface AdminService {

    List<UserSummary> listUsers(UserSession session);

    /** Удаляет пользователя и все его данные одной транзакцией. */
    void deleteUser(UserSession session, long userId);
}