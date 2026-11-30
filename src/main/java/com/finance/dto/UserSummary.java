package com.finance.dto;

import com.finance.model.Role;

/** Строка списка пользователей для админа: без финансовых данных, только счётчик операций. */
public record UserSummary(long id, String username, Role role, long transactionCount) { }