package com.finance.dto;

/** Белый список вариантов сортировки: в SQL попадают только эти фрагменты. */
public enum TransactionSort {
    DATE_DESC("t.tx_date DESC, t.id DESC"),
    DATE_ASC("t.tx_date ASC, t.id ASC"),
    AMOUNT_DESC("t.amount DESC, t.id DESC"),
    AMOUNT_ASC("t.amount ASC, t.id ASC");

    private final String sql;

    TransactionSort(String sql) {
        this.sql = sql;
    }

    public String sql() {
        return sql;
    }
}