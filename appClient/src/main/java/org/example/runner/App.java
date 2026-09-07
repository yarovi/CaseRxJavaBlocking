package org.example.runner;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.ExecutionResult;
import org.example.thread.v1.RxJavaExecutor;
import org.example.thread.TaskExecutor;

/**
 * Hello RxJava!
 *
 */

@Slf4j
public class App 
{
    public static void main(String[] args) {

        run(
                "TRADICIONAL",
                new RxJavaExecutor()
        );


    }

    private static void run(
            String name,
            TaskExecutor executor) {

        log.info(
                "\n\n========== {} ==========",
                name
        );

        ExecutionResult result =
                executor.executeTasks();

        log.info(
                """
                
                Resultado:
                Total      : {}
                Exitosos   : {}
                Fallidos   : {}
                Duración   : {} ms
                
                """,
                result.total(),
                result.successful(),
                result.failed(),
                result.totalDuration()
        );
    }
}
