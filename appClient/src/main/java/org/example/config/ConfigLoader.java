package org.example.config;

import ch.qos.logback.classic.Level;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;


import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

@Slf4j
@Getter
public class ConfigLoader {

    private static ConfigLoader instance;

    private final Properties properties;

    private final String blockingApiUrl;
    private final String reactiveApiUrl;

    private final boolean reactiveMode;

    private final int threadCount;
    private final int threadPoolSize;
    private final int timeout;

    private final Level logLevel;

    private ConfigLoader() {

        this.properties = new Properties();

        loadProperties();

        this.blockingApiUrl =
                properties.getProperty(
                        "api.blocking.url"
                );

        this.reactiveApiUrl =
                properties.getProperty(
                        "api.reactive.url"
                );

        this.reactiveMode =
                Boolean.parseBoolean(
                        properties.getProperty(
                                "api.reactive",
                                "false"
                        )
                );

        this.threadCount =
                Integer.parseInt(
                        properties.getProperty(
                                "thread.count",
                                "6"
                        )
                );

        this.threadPoolSize =
                Integer.parseInt(
                        properties.getProperty(
                                "thread.pool.size",
                                "2"
                        )
                );

        this.timeout =
                Integer.parseInt(
                        properties.getProperty(
                                "api.timeout",
                                "5000"
                        )
                );

        this.logLevel =
                Level.toLevel(
                        properties.getProperty(
                                "log.level",
                                "DEBUG"
                        )
                );
    }

    public static synchronized ConfigLoader getInstance() {

        if (instance == null) {
            instance = new ConfigLoader();
        }

        return instance;
    }

    /**
     * Devuelve automáticamente el endpoint
     * correspondiente al modo configurado.
     */
    public String getApiUrl() {

        return reactiveMode
                ? reactiveApiUrl
                : blockingApiUrl;
    }

    public String getExecutionMode() {

        return reactiveMode
                ? "REACTIVE"
                : "BLOCKING";
    }

    private void loadProperties() {

        try (
                InputStream input =
                        ConfigLoader.class
                                .getClassLoader()
                                .getResourceAsStream(
                                        "application.properties"
                                )
        ) {

            if (input == null) {

                throw new IllegalStateException(
                        "No se encontró application.properties"
                );
            }

            properties.load(input);

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Error cargando configuración",
                    e
            );
        }
    }
}
