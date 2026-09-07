package org.example;

import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.schedulers.Schedulers;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
@AllArgsConstructor
@Slf4j
public class RxJavaExecutorV2 {
    private final ConfigLoader config;
    private final ApiClient apiClient;
    private final Scheduler scheduler;

    public RxJavaExecutorV2() {
        this.config = ConfigLoader.getInstance();
        this.apiClient = new HttpApiClient();
        // Usamos computation() para operaciones CPU-bound, IO() para I/O
        this.scheduler = Schedulers.io(); // Mejor para llamadas HTTP
    }

    /**
     * Ejecuta llamadas concurrentes a la API usando RxJava
     * Método principal que demuestra concurrencia en paralelo
     */
    public void executeConcurrentCalls() {
        log.info("=== INICIANDO EJECUCIÓN CON RXJAVA ===");
        log.info("Número de hilos concurrentes: {}", config.getThreadCount());
        log.info("URL objetivo: {}", config.getApiUrl());

        long startTime = System.currentTimeMillis();

        // COUNTDOWNLATCH para esperar que todas las llamadas terminen
        CountDownLatch latch = new CountDownLatch(config.getThreadCount());

        // 1. CREAMOS UN FLUJO DE NÚMEROS QUE REPRESENTAN CADA HILO
        Observable.range(1, config.getThreadCount())
                // 2. CADA NÚMERO SE CONVIERTE EN UNA LLAMADA ASÍNCRONA
                .flatMap(i ->
                        Observable.fromCallable(() -> {
                                    // Configuramos nombre del hilo para trazabilidad
                                    Thread.currentThread().setName("RxJava-Worker-" + i);
                                    return apiClient.callApi();
                                })
                                // 3. CADA LLAMADA SE EJECUTA EN UN HILO DIFERENTE (CONCURRENCIA)
                                .subscribeOn(scheduler)
                                // 4. TIMEOUT POR SI ALGUNA LLAMADA SE TRABA
                                .timeout(config.getTimeout(), TimeUnit.MILLISECONDS)
                                // 5. MANEJO DE ERRORES INDIVIDUALES
                                .onErrorReturn(throwable -> {
                                    log.error("Error en llamada {}: {}", i, throwable.getMessage());
                                    return ApiResponse.builder()
                                            .threadName("RxJava-Worker-" + i)
                                            .statusCode(500)
                                            .responseBody("ERROR: " + throwable.getMessage())
                                            .duration(0)
                                            .success(false)
                                            .build();
                                })
                                // 6. CADA RESPUESTA SE PROCESA INDIVIDUALMENTE
                                .doOnNext(response -> {
                                    log.debug("Respuesta recibida: {}", response);
                                    latch.countDown(); // Marcamos que esta llamada terminó
                                })
                )
                // 7. ESPERAMOS QUE TODAS LAS LLAMADAS TERMINEN
                .doOnComplete(() -> {
                    try {
                        // Esperamos que todos los hilos terminen
                        latch.await(config.getTimeout() + 1000, TimeUnit.MILLISECONDS);
                    } catch (InterruptedException e) {
                        log.error("Interrupción en latch", e);
                        Thread.currentThread().interrupt();
                    }
                })
                // 8. RECOLECTAMOS TODOS LOS RESULTADOS
                .toList()
                // 9. PROCESAMOS EL RESULTADO FINAL
                .subscribe(
                        this::processResults,
                        error -> log.error("Error en ejecución RxJava: {}", error.getMessage())
                );

        // Esperamos a que termine la ejecución asíncrona
        try {
            latch.await(config.getTimeout() + 2000, TimeUnit.MILLISECONDS);
            long totalTime = System.currentTimeMillis() - startTime;
            log.info("Tiempo total de ejecución: {}ms", totalTime);
        } catch (InterruptedException e) {
            log.error("Error esperando finalización", e);
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Versión alternativa usando Parallel para mejor rendimiento
     */
    /*public void executeConcurrentCallsParallel() {
        log.info("=== INICIANDO EJECUCIÓN RXJAVA (MODO PARALLEL) ===");

        Observable.range(1, config.getThreadCount())
                .parallel(config.getThreadCount()) // Paralelismo explícito
                .runOn(scheduler)
                .map(i -> {
                    Thread.currentThread().setName("RxJava-Parallel-" + i);
                    return apiClient.callApi();
                })
                .sequential()
                .toList()
                .subscribe(
                        this::processResults,
                        error -> log.error("Error en ejecución paralela: {}", error.getMessage())
                );
    }*/

    private void processResults(List<ApiResponse> responses) {
        long successCount = responses.stream().filter(ApiResponse::isSuccess).count();
        long failCount = responses.size() - successCount;
        double avgDuration = responses.stream()
                .mapToLong(ApiResponse::getDuration)
                .average()
                .orElse(0.0);

        log.info("=== RESUMEN EJECUCIÓN RXJAVA ===");
        log.info("Total llamadas: {}", responses.size());
        log.info("Exitosas: {}", successCount);
        log.info("Fallidas: {}", failCount);
        log.info("Tiempo promedio: {}ms", String.format("%.2f", avgDuration));

        // Mostramos algunas estadísticas detalladas
        responses.stream()
                .filter(ApiResponse::isSuccess)
                .findFirst()
                .ifPresent(r -> log.info("Primera respuesta exitosa: {}", r));
    }

    public void shutdown() {
        Schedulers.shutdown();
        log.info("Schedulers de RxJava cerrados");
    }
}
