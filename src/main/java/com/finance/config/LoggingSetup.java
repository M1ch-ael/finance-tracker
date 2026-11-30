package com.finance.config;

import com.finance.exception.AppException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public final class LoggingSetup {

    private static final int MAX_FILE_BYTES = 1_000_000;
    private static final int FILES_COUNT = 5;

    private LoggingSetup() {
    }

    /** Лог идёт в консоль и в файлы logs/finance-0.log ... finance-4.log (по 1 МБ, самый старый затирается). */
    public static void init(Path logDir) {
        // формат строки: дата время УРОВЕНЬ источник - сообщение (+ стектрейс при ошибке)
        System.setProperty("java.util.logging.SimpleFormatter.format",
                "%1$tF %1$tT %4$-7s %3$s - %5$s%6$s%n");
        try {
            Files.createDirectories(logDir);

            Logger root = Logger.getLogger("");
            for (Handler handler : root.getHandlers()) {
                root.removeHandler(handler);
            }
            root.setLevel(Level.INFO);

            ConsoleHandler console = new ConsoleHandler();
            console.setLevel(Level.INFO);
            root.addHandler(console);

            String pattern = logDir.toString().replace('\\', '/') + "/finance-%g.log";
            FileHandler file = new FileHandler(pattern, MAX_FILE_BYTES, FILES_COUNT, true);
            file.setEncoding(StandardCharsets.UTF_8.name());
            file.setFormatter(new SimpleFormatter());
            file.setLevel(Level.INFO);
            root.addHandler(file);
        } catch (IOException e) {
            throw new AppException("Cannot initialize logging in " + logDir, e);
        }
    }
}