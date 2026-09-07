package org.example.runner;

import lombok.extern.slf4j.Slf4j;
import org.example.clientv2.ApiClientV2;
import org.example.clientv2.HttpApiClientV2;
import org.example.config.ConfigLoader;
import org.example.dto.ExecutionResult;
import org.example.thread.TaskExecutor;
import org.example.thread.v2.RxJavaExecutorV2;

import java.net.http.HttpClient;

@Slf4j
public class AppV2 {
    public static void main(String[] args) {

        log.info("=== RXJAVA + HTTP NON-BLOCKING ===");

        // 1. Configuración
        ConfigLoader config =
                ConfigLoader.getInstance();

        // 2. Cliente HTTP no bloqueante del JDK
        HttpClient httpClient =
                HttpClient.newHttpClient();

        // 3. Nuestro adaptador HTTP
        ApiClientV2 apiClient =
                new HttpApiClientV2(
                        config,
                        httpClient
                );

        // 4. Ejecutor RxJava
        TaskExecutor executor =
                new RxJavaExecutorV2(
                        config,
                        apiClient
                );

        ExecutionResult result =
                executor.executeTasks();

        log.info("""
                
                Resultado V2:
                Total      : {}
                Exitosos   : {}
                Fallidos   : {}
                Duración   : {} ms
                """,
                result.total(),
                result.successful(),
                result.failed(),
                result.totalDuration()
        );
    }
}
