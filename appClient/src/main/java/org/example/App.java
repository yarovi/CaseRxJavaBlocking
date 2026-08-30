package org.example;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

/**
 * Hello RxJava!
 *
 */

@Slf4j
public class App 
{
    public static void main( String[] args )
    {
        System.out.println( "Hello RxJava!" );

        log.info("Iniciando aplicación de pruebas concurrentes");

        try {
            // Ejecución tradicional
            executeWithTraditional();

            // Pequeña pausa entre ejecuciones
            TimeUnit.SECONDS.sleep(2);

            // Ejecución con RxJava
            executeWithRxJava();

        } catch (InterruptedException e) {
            log.error("Error en ejecución principal: {}", e.getMessage());
            Thread.currentThread().interrupt();
        }

        log.info("Aplicación finalizada");
    }

    private static void executeWithTraditional() {
        TaskExecutor executor = new TraditionalThreadExecutor();
        try {
            executor.executeTasks();
        } finally {
            executor.shutdown();
        }
    }

    private static void executeWithRxJava() {
        TaskExecutor executor = new RxJavaExecutor();
        try {
            executor.executeTasks();
            // Esperar que termine RxJava (es asíncrono)
            TimeUnit.SECONDS.sleep(5);
        } catch (InterruptedException e) {
            log.error("Error en ejecución RxJava: {}", e.getMessage());
            Thread.currentThread().interrupt();
        } finally {
            executor.shutdown();
        }
    }
}
