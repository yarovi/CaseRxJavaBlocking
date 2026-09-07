package org.example;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

@Slf4j
public class AppV2 {
    public static void main(String[] args) {
        /*log.info("=== APLICACIÓN DE PRUEBAS CONCURRENTES CON RXJAVA ===");

        RxJavaExecutor executor = new RxJavaExecutor();

        try {
            // EJECUCIÓN PRINCIPAL CON RXJAVA
            executor.executeConcurrentCalls();

            // Pequeña pausa para demostrar ejecución en paralelo
            TimeUnit.SECONDS.sleep(1);

            // EJECUCIÓN ALTERNATIVA (PARALLEL)
            executor.executeConcurrentCallsParallel();

            // Esperamos que termine
            TimeUnit.SECONDS.sleep(3);

        } catch (InterruptedException e) {
            log.error("Error en ejecución principal", e);
            Thread.currentThread().interrupt();
        } finally {
            executor.shutdown();
        }

        log.info("=== APLICACIÓN FINALIZADA ===");*/
    }
}
