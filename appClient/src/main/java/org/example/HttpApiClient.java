package org.example;

import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;

import java.io.IOException;
@Slf4j
public class HttpApiClient implements ApiClient {

    private final ConfigLoader config;
    private final CloseableHttpClient httpClient;

    public HttpApiClient() {
        this.config = ConfigLoader.getInstance();
        this.httpClient = HttpClients.createDefault();
    }

    @Override
    public ApiResponse callApi() throws IOException {
        long startTime = System.currentTimeMillis();
        String threadName = Thread.currentThread().getName();

        try {
            log.debug("Hilo {} iniciando llamada a API", threadName);

            HttpGet request = new HttpGet(config.getApiUrl());
            request.setHeader("Accept", "application/json");

            try (CloseableHttpResponse response = httpClient.execute(request)) {
                int statusCode = response.getStatusLine().getStatusCode();
                HttpEntity entity = response.getEntity();
                String responseBody = entity != null ? EntityUtils.toString(entity) : "";
                long duration = System.currentTimeMillis() - startTime;

                log.info("Hilo {} completado en {}ms - Status: {}",
                        threadName, duration, statusCode);

                return ApiResponse.builder()
                        .threadName(threadName)
                        .statusCode(statusCode)
                        .responseBody(responseBody)
                        .duration(duration)
                        .success(statusCode >= 200 && statusCode < 300)
                        .build();
            }
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("Hilo {} falló después de {}ms: {}", threadName, duration, e.getMessage());

            return ApiResponse.builder()
                    .threadName(threadName)
                    .statusCode(500)
                    .responseBody(e.getMessage())
                    .duration(duration)
                    .success(false)
                    .build();
        }
    }

}
