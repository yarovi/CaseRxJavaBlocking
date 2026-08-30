package org.example;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ApiResponseV2 {
    private String threadName;
    private int statusCode;
    private String responseBody;
    private long duration;
    private boolean success;

    @Override
    public String toString() {
        return String.format("Thread: %s | Status: %d | Duration: %dms | Success: %s",
                threadName, statusCode, duration, success);
    }
}
