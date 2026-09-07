package org.example.clientv1;

import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.example.config.ConfigLoader;
import org.example.response.ApiResponse;

@Slf4j
public class HttpApiClient implements ApiClient {

    private final ConfigLoader config;
    private final CloseableHttpClient httpClient;

    public HttpApiClient() {
        this.config = ConfigLoader.getInstance();
        this.httpClient = HttpClients.createDefault();
    }

    @Override
    public ApiResponse callApi() {

        long start = System.currentTimeMillis();
        String thread = Thread.currentThread().getName();

        log.info(
                "[ENTRA API] thread={} url={}",
                thread,
                config.getApiUrl()
        );

        try {

            HttpGet request =
                    new HttpGet(config.getApiUrl());

            request.setHeader(
                    "Accept",
                    "application/json"
            );

            /*
             * PUNTO BLOQUEANTE
             *
             * El hilo queda esperando aquí
             * hasta recibir la respuesta HTTP.
             */
            try (CloseableHttpResponse response =
                         httpClient.execute(request)) {

                int status =
                        response.getStatusLine()
                                .getStatusCode();

                HttpEntity entity =
                        response.getEntity();

                String body =
                        entity != null
                                ? EntityUtils.toString(entity)
                                : "";

                long duration =
                        System.currentTimeMillis() - start;

                log.info(
                        "[SALE API] thread={} duration={}ms status={}",
                        thread,
                        duration,
                        status
                );

                return ApiResponse.builder()
                        .threadName(thread)
                        .statusCode(status)
                        .responseBody(body)
                        .duration(duration)
                        .success(status >= 200 && status < 300)
                        .build();
            }

        } catch (Exception e) {

            long duration =
                    System.currentTimeMillis() - start;

            log.error(
                    "[ERROR API] thread={} duration={}ms error={}",
                    thread,
                    duration,
                    e.getMessage()
            );

            return ApiResponse.builder()
                    .threadName(thread)
                    .statusCode(500)
                    .responseBody(e.getMessage())
                    .duration(duration)
                    .success(false)
                    .build();
        }
    }

}
