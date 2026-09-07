package org.example.dto;

public record ExecutionResult(
        int total,
        long successful,
        long failed,
        long totalDuration
) {
}
