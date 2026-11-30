package com.finance.web;

import com.finance.exception.AppException;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class WebServer {

    private static final Logger LOG = Logger.getLogger(WebServer.class.getName());

    private final int port;
    private final HttpServer server;
    private final ExecutorService executor;

    public WebServer(int port, int threads) {
        this.port = port;
        HttpServer created;
        try {
            created = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        } catch (IOException e) {
            throw new AppException("Cannot start web server on port " + port
                    + ". Is the port already in use?", e);
        }
        this.server = created;
        this.executor = Executors.newFixedThreadPool(threads);
        this.server.setExecutor(executor);
    }

    public void register(String path, HttpHandler handler) {
        server.createContext(path, handler);
    }

    public void start() {
        server.start();
        LOG.info("Web server started: http://localhost:" + port);
    }

    public void stop() {
        server.stop(1); // ждём до 1 секунды, пока завершатся текущие запросы
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        LOG.info("Web server stopped");
    }
}