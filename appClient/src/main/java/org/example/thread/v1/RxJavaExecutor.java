package org.example.thread.v1;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.clientv1.ApiClient;
import org.example.response.ApiResponse;
import org.example.clientv1.HttpApiClient;
import org.example.config.ConfigLoader;
import org.example.dto.ExecutionResult;
import org.example.thread.TaskExecutor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;


@AllArgsConstructor
@Slf4j
public class RxJavaExecutor implements TaskExecutor {

    private final ConfigLoader config;
    private final ApiClient apiClient;

    public RxJavaExecutor() {
        this.config = ConfigLoader.getInstance();
        this.apiClient = new HttpApiClient();
    }

    @Override
    public ExecutionResult executeTasks() {

        int taskCount =
                config.getThreadCount();

        int poolSize =
                config.getThreadPoolSize();

        log.info(
                "Ejecutando {} tareas con pool de {} threads",
                taskCount,
                poolSize
        );

        ExecutorService executor =
                Executors.newFixedThreadPool(
                        poolSize
                );

        long start =
                System.currentTimeMillis();

        try {

            List<Future<ApiResponse>> futures =
                    new ArrayList<>();

            for (int taskId = 1;
                 taskId <= taskCount;
                 taskId++) {

                int id = taskId;

                log.info(
                        "[SUBMIT] Task {}",
                        id
                );

                Future<ApiResponse> future =
                        executor.submit(() -> {

                            log.info(
                                    "[START] Task {} -> {}",
                                    id,
                                    Thread.currentThread().getName()
                            );

                            ApiResponse result =
                                    apiClient.callApi();

                            log.info(
                                    "[END] Task {} -> {}",
                                    id,
                                    Thread.currentThread().getName()
                            );

                            return result;
                        });

                futures.add(future);
            }

            List<ApiResponse> responses =
                    new ArrayList<>();

            for (Future<ApiResponse> future : futures) {

                try {

                    responses.add(
                            future.get()
                    );

                } catch (Exception e) {

                    log.error(
                            "Error procesando future",
                            e
                    );
                }
            }

            long total =
                    System.currentTimeMillis()
                            - start;

            return buildResult(
                    responses,
                    total
            );

        } finally {

            executor.shutdown();
        }
    }

    @Override
    public void shutdown() {
        log.info("RxJavaExecutor shutdown");
    }

    private ExecutionResult buildResult(
            List<ApiResponse> responses,
            long totalDuration) {

        long success =
                responses.stream()
                        .filter(ApiResponse::isSuccess)
                        .count();

        return new ExecutionResult(
                responses.size(),
                success,
                responses.size() - success,
                totalDuration
        );
    }
}
