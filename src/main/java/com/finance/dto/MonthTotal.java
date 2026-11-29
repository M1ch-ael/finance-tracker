package com.finance.dto;

import java.math.BigDecimal;

public record MonthTotal(int month, BigDecimal income, BigDecimal expense) {

    public BigDecimal balance() {
        return income.subtract(expense);
    }
}