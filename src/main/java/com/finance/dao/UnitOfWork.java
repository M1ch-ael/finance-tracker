package com.finance.dao;

import java.util.function.Supplier;

/** Выполняет группу операций с БД как одну транзакцию: всё применяется или ничего. */
public interface UnitOfWork {

    <T> T execute(Supplier<T> work);

    default void run(Runnable work) {
        execute(() -> {
            work.run();
            return null;
        });
    }
}