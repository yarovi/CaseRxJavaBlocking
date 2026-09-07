package org.example.clientv2;

import io.reactivex.rxjava3.core.Single;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.config.ConfigLoader;
import org.example.response.ApiResponse;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@AllArgsConstructor
@Slf4j
public class HttpApiClientV2  implements ApiClientV2 {

    private final ConfigLoader config;
    private final HttpClient httpClient;

    @Override
    public Single<ApiResponse> callApi() {
        long startTime = System.currentTimeMillis();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.getApiUrl()))
                .header("Accept", "application/json")
                .GET()
                .build();

        log.info(
                "[HTTP-SUBMIT] thread={} url={}",
                Thread.currentThread().getName(),
                config.getApiUrl()
        );

        return Single.fromCompletionStage(
                        httpClient.sendAsync(
                                request,
                                HttpResponse.BodyHandlers.ofString()
                        )
                )
                .map(response -> {

                    long duration =
                            System.currentTimeMillis() - startTime;

                    log.info(
                            "[HTTP-RESPONSE] thread={} duration={}ms status={}",
                            Thread.currentThread().getName(),
                            duration,
                            response.statusCode()
                    );

                    return ApiResponse.builder()
                            .threadName(Thread.currentThread().getName())
                            .statusCode(response.statusCode())
                            .responseBody(response.body())
                            .duration(duration)
                            .success(
                                    response.statusCode() >= 200
                                            && response.statusCode() < 300
                            )
                            .build();
                });
    }

}
