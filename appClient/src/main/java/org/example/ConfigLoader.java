package org.example;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.event.Level;

import java.io.InputStream;
import java.util.Properties;

@Slf4j
@Getter
public class ConfigLoader {
    private static ConfigLoader instance;
    private final Properties properties;
    private final String apiUrl;
    private final int threadCount;
    private final int threadPoolSize;
    private final int timeout;
    private final Level logLevel;

    private ConfigLoader() {
        this.properties = new Properties();
        loadProperties();
        this.apiUrl = properties.getProperty("api.urlv3");
        this.threadCount = Integer.parseInt(properties.getProperty("thread.count", "5"));
        this.threadPoolSize = Integer.parseInt(properties.getProperty("thread.pool.size", "10"));
        this.timeout = Integer.parseInt(properties.getProperty("api.timeout", "5000"));

        String levelStr = properties.getProperty("log.level", "INFO");
        this.logLevel = Level.valueOf(levelStr.toUpperCase());
    }

    public static synchronized ConfigLoader getInstance() {
        if (instance == null) {
            instance = new ConfigLoader();
        }
        return instance;
    }

    private void loadProperties() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            if (input == null) {
                log.error("No se pudo encontrar el archivo application.properties");
                throw new RuntimeException("Archivo de propiedades no encontrado");
            }
            properties.load(input);
            log.info("Propiedades cargadas exitosamente");
        } catch (Exception e) {
            log.error("Error cargando propiedades: {}", e.getMessage());
            throw new RuntimeException("Error cargando propiedades", e);
        }
    }
}
