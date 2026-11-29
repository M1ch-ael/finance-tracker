package com.finance.ui;

/** Пункт выпадающего списка: подпись для человека и значение для программы. */
public record Option<T>(String label, T value) {

    @Override
    public String toString() {
        return label;
    }
}