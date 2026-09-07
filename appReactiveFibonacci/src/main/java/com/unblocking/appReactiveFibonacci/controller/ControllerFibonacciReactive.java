package com.unblocking.appReactiveFibonacci.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("api/v2/fibonacci")
public class ControllerFibonacciReactive {
    //@Autowired
    //private FibonacciService fibonacciService;

    @GetMapping()
    public String hello() {
        return "Hello from ControllerFibonacci!";
    }

    @GetMapping("/simulacion-realista")
    public Mono<Map<String, Object>> simulacionRealista() {
        long inicio = System.currentTimeMillis();

        // 1. I/O simulado (no bloqueante) - como consulta a BD reactiva
        Mono<String> ioSimulado = Mono.delay(Duration.ofMillis(500))
                .thenReturn("I/O completado");

        // 2. CPU intensivo (se ejecuta en scheduler dedicado)
        Mono<Double> cpuResult = Mono.fromCallable(() -> calcularPi(1_000_000))
                .subscribeOn(Schedulers.boundedElastic()); // Pool para operaciones bloqueantes

        // 3. Llamada externa async (no bloqueante)
        Mono<String> datosExternos = llamadaExternaNoBloqueante()
                .subscribeOn(Schedulers.parallel());

        // Combina todo de forma reactiva
        return Mono.zip(ioSimulado, cpuResult, datosExternos)
                .map(tuple -> {
                    long fin = System.currentTimeMillis();
                    Map<String, Object> response = new HashMap<>();
                    response.put("tiempo", fin - inicio);
                    response.put("cpuResult", tuple.getT2());
                    response.put("datosExternos", tuple.getT3());
                    return response;
                });
    }

    private double calcularPi(int iteraciones) {
        double pi = 0;
        for (int i = 0; i < iteraciones; i++) {
            pi += Math.pow(-1, i) / (2 * i + 1);
        }
        return pi * 4;
    }

    private Mono<String> llamadaExternaNoBloqueante() {
        // Simula llamada HTTP reactiva con WebClient
        return Mono.delay(Duration.ofMillis(1000))
                .thenReturn("Datos externos reactivos");

        // En la vida real sería:
        // return webClient.get()
        //         .uri("https://api.externa.com/datos")
        //         .retrieve()
        //         .bodyToMono(String.class);
    }

    @GetMapping("/simulacion-realista2")
    public Mono<Map<String, Object>> simulacionRealista2() {
        long inicio = System.currentTimeMillis();
        Mono<String> ioSimulado =
                Mono.delay(Duration.ofMillis(500))
                        .thenReturn("I/O completado")
                        .doOnSubscribe(s ->
                                System.out.printf(
                                        "[IO-START] thread=%s%n",
                                        Thread.currentThread().getName()
                                ))
                        .doOnSuccess(value ->
                                System.out.printf(
                                        "[IO-END] value=%s thread=%s%n",
                                        value,
                                        Thread.currentThread().getName()
                                ));

        Mono<Double> cpuResult =
                Mono.fromCallable(() -> calcularPi(1_000_000))
                        .subscribeOn(Schedulers.parallel())
                        .doOnSubscribe(s ->
                                System.out.printf(
                                        "[CPU-START] thread=%s%n",
                                        Thread.currentThread().getName()
                                ))
                        .doOnSuccess(value ->
                                System.out.printf(
                                        "[CPU-END] thread=%s%n",
                                        Thread.currentThread().getName()
                                ));

        Mono<String> datosExternos =
                llamadaExternaNoBloqueante()
                        .doOnSubscribe(s ->
                                System.out.printf(
                                        "[EXTERNAL-START] thread=%s%n",
                                        Thread.currentThread().getName()
                                ))
                        .doOnSuccess(value ->
                                System.out.printf(
                                        "[EXTERNAL-END] value=%s thread=%s%n",
                                        value,
                                        Thread.currentThread().getName()
                                ));

        return Mono.zip(
                        ioSimulado,
                        cpuResult,
                        datosExternos
                )
                .doOnSubscribe(s ->
                        System.out.printf(
                                "[ZIP-SUBSCRIBE] thread=%s%n",
                                Thread.currentThread().getName()
                        )
                )
                .doOnNext(tuple ->
                        System.out.printf(
                                "[ZIP-READY] Ya tengo los 3 resultados | thread=%s%n",
                                Thread.currentThread().getName()
                        )
                )
                .map(tuple -> {

                    System.out.printf(
                            "[MAP] Construyendo respuesta | thread=%s%n",
                            Thread.currentThread().getName()
                    );

                    long fin = System.currentTimeMillis();

                    Map<String, Object> response = new HashMap<>();

                    response.put("tiempo", fin - inicio);
                    response.put("io", tuple.getT1());
                    response.put("cpuResult", tuple.getT2());
                    response.put("datosExternos", tuple.getT3());

                    return response;
                });
    }
}
