package com.finance.dto;

import com.finance.model.Role;

public record UserSession(long id, String username, Role role) { }