package com.finance.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** monthStart — первое число месяца, к которому относится лимит. */
public record Budget(long id, long userId, long categoryId, LocalDate monthStart, BigDecimal limitAmount) { }