package com.finance.config;

import java.util.logging.LogManager;

/** Откладывает закрытие логов до конца нашего shutdown hook, чтобы не терять последние сообщения. */
public class AppLogManager extends LogManager {

    @Override
    public void reset() {
        // JDK вызывает reset() в собственном хуке завершения: пропускаем, закроем логи сами в конце
    }

    public void shutdownLogging() {
        super.reset();
    }
}