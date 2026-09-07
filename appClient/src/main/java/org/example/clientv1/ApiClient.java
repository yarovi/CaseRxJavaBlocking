package org.example.clientv1;

import org.example.response.ApiResponse;

public interface ApiClient {
    ApiResponse callApi() throws Exception;
}