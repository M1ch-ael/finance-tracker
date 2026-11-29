package com.finance.model;

public record Category(long id, long userId, String name, TransactionType type) { }