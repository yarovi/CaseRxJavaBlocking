package org.example.thread.v2;

import io.reactivex.rxjava3.core.Observable;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.clientv2.ApiClientV2;
import org.example.dto.ExecutionResult;
import org.example.response.ApiResponse;
import org.example.config.ConfigLoader;
import org.example.thread.TaskExecutor;

import java.util.List;


@AllArgsConstructor
@Slf4j
public class RxJavaExecutorV2 implements TaskExecutor {
    private final ConfigLoader config;
    private final ApiClientV2 apiClient;


    @Override
    public ExecutionResult executeTasks() {

        int taskCount = config.getThreadCount();

        long startTime = System.currentTimeMillis();

        log.info(
                "Ejecutando {} tareas NON-BLOCKING",
                taskCount
        );

        List<ApiResponse> responses =
                Observable.range(1, taskCount)

                        .doOnNext(taskId ->
                                log.info(
                                        "[EMIT] Task {} thread={}",
                                        taskId,
                                        Thread.currentThread().getName()
                                )
                        )

                        .flatMapSingle(taskId ->

                                apiClient.callApi()

                                        .doOnSubscribe(disposable ->
                                                log.info(
                                                        "[TASK-START] Task {} thread={}",
                                                        taskId,
                                                        Thread.currentThread().getName()
                                                )
                                        )

                                        .doOnSuccess(response ->
                                                log.info(
                                                        "[TASK-END] Task {} thread={}",
                                                        taskId,
                                                        Thread.currentThread().getName()
                                                )
                                        )

                                        .onErrorReturn(error -> {

                                            log.error(
                                                    "[TASK-ERROR] Task {} error={}",
                                                    taskId,
                                                    error.getMessage()
                                            );

                                            return new ApiResponse(
                                                    Thread.currentThread().getName(),
                                                    500,
                                                    error.getMessage(),
                                                    0,
                                                    false
                                            );
                                        })
                        )

                        .toList()
                        .blockingGet();

        long totalDuration =
                System.currentTimeMillis() - startTime;

        long successful =
                responses.stream()
                        .filter(ApiResponse::isSuccess)
                        .count();

        return new ExecutionResult(
                responses.size(),
                successful,
                responses.size() - successful,
                totalDuration
        );
    }

    @Override
    public void shutdown() {

    }
}
