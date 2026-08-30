package org.example;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
@AllArgsConstructor
@Slf4j
public class HttpApiClientV2  implements ApiClientV2 {
    private final HttpClient httpClient;
    private final ConfigLoader config;

    public HttpApiClientV2() {
        this.config = ConfigLoader.getInstance();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(config.getTimeout()))
                .build();
    }

    @Override
    public ApiResponseV2 callApi() {
        long startTime = System.currentTimeMillis();
        String threadName = Thread.currentThread().getName();

        try {
            log.debug("Hilo {} iniciando llamada", threadName);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(config.getApiUrl()))
                    .header("Accept", "application/json")
                    .timeout(Duration.ofMillis(config.getTimeout()))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            long duration = System.currentTimeMillis() - startTime;

            ApiResponseV2 apiResponse = ApiResponseV2.builder()
                    .threadName(threadName)
                    .statusCode(response.statusCode())
                    .responseBody(response.body())
                    .duration(duration)
                    .success(response.statusCode() >= 200 && response.statusCode() < 300)
                    .build();

            log.info("Hilo {} completado en {}ms - Status: {}",
                    threadName, duration, response.statusCode());

            return apiResponse;

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("Hilo {} falló: {}", threadName, e.getMessage());

            return ApiResponseV2.builder()
                    .threadName(threadName)
                    .statusCode(500)
                    .responseBody("Error: " + e.getMessage())
                    .duration(duration)
                    .success(false)
                    .build();
        }
    }
}
