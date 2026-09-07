package org.example.thread;

import org.example.dto.ExecutionResult;

public interface TaskExecutor {
    ExecutionResult executeTasks();
    void shutdown();
}
