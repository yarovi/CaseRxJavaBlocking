package org.example.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.ToString;

@Data
@Builder
@ToString
@AllArgsConstructor
public class ApiResponse {
    private String threadName;
    private int statusCode;
    private String responseBody;
    private long duration;
    private boolean success;
}
