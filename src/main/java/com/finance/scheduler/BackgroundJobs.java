package com.finance.scheduler;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Периодические задачи в одном фоновом потоке. */
public class BackgroundJobs {

    private static final Logger LOG = Logger.getLogger(BackgroundJobs.class.getName());

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "background-jobs");
        thread.setDaemon(true);
        return thread;
    });

    public void every(String name, Duration initialDelay, Duration period, Runnable job) {
        scheduler.scheduleWithFixedDelay(() -> {
            try {
                job.run();
            } catch (RuntimeException e) {
                // без этого одно исключение навсегда отменило бы все следующие запуски задачи
                LOG.log(Level.SEVERE, "Background job failed: " + name, e);
            }
        }, initialDelay.toSeconds(), period.toSeconds(), TimeUnit.SECONDS);
        LOG.info("Background job scheduled: " + name + ", every " + period.toMinutes() + " min");
    }

    public void stop() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        LOG.info("Background jobs stopped");
    }
}