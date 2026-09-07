package org.example;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@Slf4j
public class TraditionalThreadExecutor  implements TaskExecutor {
    private final ConfigLoader config;
    private final ApiClient apiClient;
    private final ExecutorService executorService;
    private final List<Future<ApiResponse>> futures;

    public TraditionalThreadExecutor() {
        this.config = ConfigLoader.getInstance();
        this.apiClient = new HttpApiClient();
        this.executorService = Executors.newFixedThreadPool(config.getThreadPoolSize());
        this.futures = new ArrayList<>();
    }

    @Override
    public void executeTasks() {
        log.info("Iniciando ejecución tradicional con {} hilos", config.getThreadCount());

        for (int i = 0; i < config.getThreadCount(); i++) {
            int taskId = i;
            Future<ApiResponse> future = executorService.submit(() -> {
                Thread.currentThread().setName("Traditional-Thread-" + taskId);
                return apiClient.callApi();
            });
            futures.add(future);
        }

        processResults();
    }

    private void processResults() {
        log.info("Procesando resultados de la ejecución tradicional...");

        int successCount = 0;
        int failCount = 0;
        long totalDuration = 0;

        for (Future<ApiResponse> future : futures) {
            try {
                ApiResponse response = future.get(config.getTimeout(), TimeUnit.MILLISECONDS);
                totalDuration += response.getDuration();

                if (response.isSuccess()) {
                    successCount++;
                } else {
                    failCount++;
                }
                log.debug("Resultado: {}", response);

            } catch (Exception e) {
                failCount++;
                log.error("Error obteniendo resultado: {}", e.getMessage());
            }
        }

        log.info("=== RESUMEN EJECUCIÓN TRADICIONAL ===");
        log.info("Total: {} | Exitosos: {} | Fallidos: {}",
                config.getThreadCount(), successCount, failCount);
        log.info("Tiempo promedio: {}ms",
                config.getThreadCount() > 0 ? totalDuration / config.getThreadCount() : 0);
    }

    @Override
    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(10, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("ExecutorService cerrado");
    }
}
