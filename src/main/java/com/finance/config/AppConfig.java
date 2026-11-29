package com.finance.config;

import com.finance.exception.AppException;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class AppConfig {

    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    public static AppConfig load(Path path) {
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException e) {
            throw new AppException("Cannot read config file: " + path
                    + ". Copy config.properties.example to config.properties", e);
        }
        return new AppConfig(props);
    }

    public String get(String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new AppException("Missing config key: " + key);
        }
        return value;
    }

    public int getInt(String key) {
        String value = get(key);
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new AppException("Config key " + key + " must be an integer: " + value, e);
        }
    }
}