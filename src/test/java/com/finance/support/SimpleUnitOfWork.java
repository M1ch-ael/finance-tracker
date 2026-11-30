package com.finance.support;

import com.finance.dao.UnitOfWork;

import java.util.function.Supplier;

/** В памяти откатывать нечего: просто выполняет работу. Откат проверяется отдельно, на настоящей БД. */
public class SimpleUnitOfWork implements UnitOfWork {

    @Override
    public <T> T execute(Supplier<T> work) {
        return work.get();
    }
}