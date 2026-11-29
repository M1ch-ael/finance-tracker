package com.finance.web;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

@FunctionalInterface
public interface ApiAction {
    void execute(HttpExchange exchange) throws IOException;
}