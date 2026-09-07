package org.example.clientv2;

import io.reactivex.rxjava3.core.Single;
import org.example.response.ApiResponse;

public interface ApiClientV2 {
    Single<ApiResponse> callApi();
}
