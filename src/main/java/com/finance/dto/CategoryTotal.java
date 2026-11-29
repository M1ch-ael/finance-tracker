package com.finance.dto;

import java.math.BigDecimal;

public record CategoryTotal(long categoryId, String categoryName, BigDecimal total,
                            long count, BigDecimal average) { }