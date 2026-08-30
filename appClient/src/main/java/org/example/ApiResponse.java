package org.example;

import lombok.Builder;
import lombok.Data;
import lombok.ToString;

@Data
@Builder
@ToString
public class ApiResponse {
    private String threadName;
    private int statusCode;
    private String responseBody;
    private long duration;
    private boolean success;
}
