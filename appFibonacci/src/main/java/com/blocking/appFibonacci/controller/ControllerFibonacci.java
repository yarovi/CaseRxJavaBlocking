package com.blocking.appFibonacci.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
@Slf4j
@RestController
@RequestMapping("api/v1/fibonacci")
public class ControllerFibonacci {
    @Autowired
    private TaskExecutor taskExecutor;

    @GetMapping()
    public String hello() {
        return "Hello from ControllerFibonacci!";
    }

    @GetMapping("/simulacion-realista")
    public ResponseEntity<Map<String, Object>> simulacionRealista() {
        Map<String, Object> response = new HashMap<>();
        long inicio = System.currentTimeMillis();

        log.info("Iniciando simulación realista...");
        // 1. Simula I/O (como consulta a BD)
        sleepSimulado(500);

        // 2. Simula CPU (cálculo pesado)
        double resultadoCPU = calcularPi(1_000_000);

        // 3. Simula llamada externa async
        CompletableFuture<String> externo = CompletableFuture.supplyAsync(() -> {
            sleepSimulado(1000);
            return "Datos externos";
        }, taskExecutor);

        String datosExternos = externo.join();

        long fin = System.currentTimeMillis();
        response.put("tiempo", fin - inicio);
        response.put("cpuResult", resultadoCPU);
        response.put("datosExternos", datosExternos);
        log.info("Simulación realista completada en {} ms", fin - inicio);
        return ResponseEntity.ok(response);
    }

    private double calcularPi(int iteraciones) {
        double pi = 0;
        for (int i = 0; i < iteraciones; i++) {
            pi += Math.pow(-1, i) / (2 * i + 1);
        }
        return pi * 4;
    }

    private void sleepSimulado(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
