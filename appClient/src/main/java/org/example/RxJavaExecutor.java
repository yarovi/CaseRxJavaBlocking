package org.example;

import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.schedulers.Schedulers;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

@Slf4j
public class RxJavaExecutor implements TaskExecutor {
    private final ConfigLoader config;
    private final ApiClient apiClient;
    private final Scheduler scheduler;
    private io.reactivex.rxjava3.disposables.Disposable disposable;

    public RxJavaExecutor() {
        this.config = ConfigLoader.getInstance();
        this.apiClient = new HttpApiClient();
        this.scheduler = Schedulers.computation();
    }

    @Override
    public void executeTasks() {
        log.info("Iniciando ejecución RxJava con {} hilos", config.getThreadCount());

        long startTime = System.currentTimeMillis();

        disposable = Observable.range(1, config.getThreadCount())
                .subscribeOn(scheduler)
                .flatMap(i ->
                        Observable.fromCallable(() -> {
                                    Thread.currentThread().setName("RxJava-Thread-" + i);
                                    return apiClient.callApi();
                                })
                                .subscribeOn(scheduler)
                                .timeout(config.getTimeout(), TimeUnit.MILLISECONDS)
                                .onErrorReturn(throwable -> {
                                    log.error("Error en llamada RxJava: {}", throwable.getMessage());
                                    return ApiResponse.builder()
                                            .threadName("RxJava-Thread-" + i)
                                            .statusCode(500)
                                            .responseBody(throwable.getMessage())
                                            .duration(0)
                                            .success(false)
                                            .build();
                                })
                )
                .doOnNext(response -> {
                    log.debug("Respuesta RxJava: {}", response);
                })
                .toList()
                .subscribe(
                        responses -> {
                            long totalDuration = System.currentTimeMillis() - startTime;
                            processResults(responses, totalDuration);
                        },
                        error -> {
                            log.error("Error en ejecución RxJava: {}", error.getMessage());
                        }
                );
    }

    private void processResults(java.util.List<ApiResponse> responses, long totalDuration) {
        long successCount = responses.stream().filter(ApiResponse::isSuccess).count();
        long failCount = responses.size() - successCount;
        double avgDuration = responses.stream()
                .mapToLong(ApiResponse::getDuration)
                .average()
                .orElse(0.0);

        log.info("=== RESUMEN EJECUCIÓN RXJAVA ===");
        log.info("Total: {} | Exitosos: {} | Fallidos: {}",
                responses.size(), successCount, failCount);
        log.info("Tiempo promedio: {}ms | Total: {}ms",
                avgDuration, totalDuration);
    }

    @Override
    public void shutdown() {
        if (disposable != null && !disposable.isDisposed()) {
            disposable.dispose();
        }
        Schedulers.shutdown();
        log.info("Schedulers de RxJava cerrados");
    }
}
