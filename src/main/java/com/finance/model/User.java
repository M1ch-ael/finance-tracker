package com.finance.model;

public record User(long id, String username, String passwordHash, String salt, Role role) { }