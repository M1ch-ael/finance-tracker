package com.finance.dto;

import java.math.BigDecimal;

public record PeriodSummary(BigDecimal income, BigDecimal expense) {

    public BigDecimal balance() {
        return income.subtract(expense);
    }
}