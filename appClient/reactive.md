# Laboratorio RxJava: V1 Blocking vs V2 Non-Blocking

## 1. Objetivo del laboratorio

Comparar dos implementaciones manteniendo **RxJava 3** como elemento
común:

``` text
V1 = RxJava + cliente HTTP bloqueante
V2 = RxJava + JDK HttpClient.sendAsync()
```

La variable que queremos observar es el comportamiento del cliente HTTP.

------------------------------------------------------------------------

## 2. Arquitectura conceptual

``` text
V1 BLOCKING

RxJava
   ↓
HttpApiClient
   ↓
Apache HttpClient
   ↓
execute(...)
   ↓
THREAD BLOQUEADO esperando respuesta
```

``` text
V2 NON-BLOCKING

RxJava
   ↓
HttpApiClientV2
   ↓
JDK HttpClient
   ↓
sendAsync(...)
   ↓
CompletionStage
   ↓
Single<ApiResponse>
   ↓
el thread NO permanece esperando la respuesta
```

### Mnemotecnia

``` text
execute()   = "hago la llamada y espero"
sendAsync() = "hago la llamada y me avisas cuando termine"
```

------------------------------------------------------------------------

## 3. Estructura propuesta

``` text
org.example
│
├── clientv1
│   ├── ApiClient
│   └── HttpApiClient
│
├── clientv2
│   ├── ApiClientV2
│   └── HttpApiClientV2
│
├── response
│   └── ApiResponse
│
├── config
│   └── ConfigLoader
│
├── dto
│   └── ExecutionResult
│
├── thread
│   ├── v1
│   │   └── RxJavaExecutor
│   └── v2
│       ├── TaskExecutor
│       └── RxJavaExecutorV2
│
└── runner
    ├── App
    └── AppV2
```

`ApiResponse` puede reutilizarse en ambas versiones porque el dato
resultante es el mismo. Lo que cambia es **cómo se obtiene**.

------------------------------------------------------------------------

## 4. Contrato V1 vs V2

### V1 bloqueante

``` java
public interface ApiClient {

    ApiResponse callApi();

}
```

Su lectura conceptual es:

``` text
llamo → espero → obtengo ApiResponse
```

### V2 no bloqueante

``` java
public interface ApiClientV2 {

    Single<ApiResponse> callApi();

}
```

Su lectura conceptual es:

``` text
llamo → recibo una representación del resultado futuro
      → continúo cuando la respuesta esté disponible
```

------------------------------------------------------------------------

## 5. Cliente HTTP V2

La pieza clave es `java.net.http.HttpClient`.

``` java
@Slf4j
@RequiredArgsConstructor
public class HttpApiClientV2 implements ApiClientV2 {

    private final ConfigLoader config;
    private final HttpClient httpClient;

    @Override
    public Single<ApiResponse> callApi() {

        long startTime = System.currentTimeMillis();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.getApiUrl()))
                .header("Accept", "application/json")
                .GET()
                .build();

        log.info(
                "[HTTP-SUBMIT] thread={} url={}",
                Thread.currentThread().getName(),
                config.getApiUrl()
        );

        return Single.fromCompletionStage(
                httpClient.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                )
        )
        .map(response -> {

            long duration =
                    System.currentTimeMillis() - startTime;

            log.info(
                    "[HTTP-RESPONSE] thread={} duration={}ms status={}",
                    Thread.currentThread().getName(),
                    duration,
                    response.statusCode()
            );

            return ApiResponse.builder()
                    .threadName(Thread.currentThread().getName())
                    .statusCode(response.statusCode())
                    .responseBody(response.body())
                    .duration(duration)
                    .success(
                            response.statusCode() >= 200
                                    && response.statusCode() < 300
                    )
                    .build();
        });
    }
}
```

La transformación fundamental es:

``` text
sendAsync()
     ↓
CompletableFuture / CompletionStage
     ↓
Single.fromCompletionStage(...)
     ↓
Single<ApiResponse>
```

------------------------------------------------------------------------

## 6. ¿Por qué reutilizamos `ApiResponse`?

Si ambas versiones producen:

``` text
threadName
statusCode
responseBody
duration
success
```

no necesitamos:

``` text
ApiResponse
ApiResponseV2
```

Podemos compartir:

``` java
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
```

Lo que cambia entre las versiones es el mecanismo:

``` text
V1 → ApiResponse
     obtenido bloqueando

V2 → Single<ApiResponse>
     obtenido asincrónicamente
```

------------------------------------------------------------------------

## 7. Lombok y el getter boolean

Con:

``` java
@Data
public class ApiResponse {

    private boolean success;
}
```

Lombok genera:

``` java
public boolean isSuccess()
```

Por eso en Stream API:

``` java
long successful =
        responses.stream()
                .filter(ApiResponse::isSuccess)
                .count();
```

es correcto.

No:

``` java
.filter(ApiResponse::success)
```

Ese estilo correspondería a un `record`:

``` java
record ApiResponse(boolean success) {}
```

donde el accessor sería:

``` java
response.success();
```

### Recordatorio

``` text
POJO + Lombok           record

getStatusCode()         statusCode()
getDuration()           duration()
isSuccess()             success()
```

------------------------------------------------------------------------

## 8. Inyección por constructor

`RxJavaExecutorV2` depende de:

``` java
private final ConfigLoader config;
private final ApiClientV2 apiClient;
```

Podemos utilizar:

``` java
@RequiredArgsConstructor
```

``` java
@Slf4j
@RequiredArgsConstructor
public class RxJavaExecutorV2 implements TaskExecutor {

    private final ConfigLoader config;
    private final ApiClientV2 apiClient;

    @Override
    public ExecutionResult executeTasks() {
        // ...
    }
}
```

Lombok genera conceptualmente:

``` java
public RxJavaExecutorV2(
        ConfigLoader config,
        ApiClientV2 apiClient
) {
    this.config = config;
    this.apiClient = apiClient;
}
```

Por eso esto NO funciona:

``` java
new RxJavaExecutorV2();
```

Debemos proporcionar sus dependencias.

------------------------------------------------------------------------

## 9. `@AllArgsConstructor` vs `@RequiredArgsConstructor`

### `@AllArgsConstructor`

Genera un constructor con **todos los atributos**.

``` text
@AllArgsConstructor
        ↓
"constructor con todos mis campos"
```

### `@RequiredArgsConstructor`

Genera constructor para campos requeridos:

-   `final`
-   `@NonNull`

``` text
@RequiredArgsConstructor
        ↓
"constructor con lo necesario para que el objeto exista"
```

Para servicios/adaptadores con inyección por constructor suele expresar
mejor la intención.

------------------------------------------------------------------------

## 10. `HttpApiClientV2` también tiene dependencias

Si tenemos:

``` java
@RequiredArgsConstructor
public class HttpApiClientV2 implements ApiClientV2 {

    private final ConfigLoader config;
    private final HttpClient httpClient;
}
```

no podemos hacer:

``` java
new HttpApiClientV2();
```

Necesitamos:

``` java
new HttpApiClientV2(
        config,
        httpClient
);
```

------------------------------------------------------------------------

## 11. `AppV2` como Composition Root

El `main` puede encargarse de crear y conectar las dependencias:

``` java
@Slf4j
public class AppV2 {

    public static void main(String[] args) {

        log.info("=== RXJAVA + HTTP NON-BLOCKING ===");

        ConfigLoader config =
                ConfigLoader.getInstance();

        HttpClient httpClient =
                HttpClient.newHttpClient();

        ApiClientV2 apiClient =
                new HttpApiClientV2(
                        config,
                        httpClient
                );

        TaskExecutor executor =
                new RxJavaExecutorV2(
                        config,
                        apiClient
                );

        ExecutionResult result =
                executor.executeTasks();

        log.info("Resultado: {}", result);
    }
}
```

Visualmente:

``` text
                    AppV2
              Composition Root
                     │
          ┌──────────┴──────────┐
          │                     │
   ConfigLoader             HttpClient
          │                     │
          └──────────┬──────────┘
                     ▼
              HttpApiClientV2
                     │
                 ApiClientV2
                     │
                     ▼
              RxJavaExecutorV2
                     │
                TaskExecutor
```

El `main` conoce las implementaciones y **ensambla** el grafo de
objetos.

Las clases internas dependen principalmente de contratos.

------------------------------------------------------------------------

## 12. Relación con SOLID

En:

``` java
private final ApiClientV2 apiClient;
```

preferimos depender de:

``` text
ApiClientV2
   ↑
interfaz
```

y no directamente de:

``` text
HttpApiClientV2
```

La relación es:

``` text
RxJavaExecutorV2
       │
       ▼
   ApiClientV2
       ▲
       │
HttpApiClientV2
```

Esto facilita reemplazar la implementación:

``` text
ApiClientV2
   ├── HttpApiClientV2
   └── MockApiClientV2
```

sin modificar el ejecutor.

Es una aplicación del **Dependency Inversion Principle (DIP)**.

------------------------------------------------------------------------

## 13. Scheduler en V1 vs V2

### V1

Con una llamada bloqueante:

``` java
httpClient.execute(...)
```

utilizamos un Scheduler/pool para evitar bloquear `main`.

Pero el bloqueo sigue existiendo:

``` text
Scheduler
   ↓
Thread worker
   ↓
execute()
   ↓
████████████████
THREAD BLOQUEADO
████████████████
```

El Scheduler **mueve el bloqueo**, no lo elimina.

### V2

Con:

``` java
httpClient.sendAsync(...)
```

la operación devuelve un resultado futuro.

``` text
Thread
   ↓
sendAsync()
   ↓
registra operación
   ↓
thread puede quedar disponible
   ↓
...
respuesta
   ↓
CompletionStage completa
   ↓
Single continúa
```

Por eso no necesitamos agregar `Schedulers.io()` únicamente para
esconder una llamada HTTP bloqueante.

------------------------------------------------------------------------

## 14. Regla crítica: no volver a introducir bloqueo

Dentro del cliente V2 debemos evitar:

``` java
future.get();
future.join();
single.blockingGet();
```

porque volveríamos a esperar síncronamente el resultado.

El cliente debe mantener:

``` java
return Single.fromCompletionStage(
        httpClient.sendAsync(...)
);
```

En el borde del laboratorio sí podemos esperar el resultado global para
que el programa de consola no termine antes:

``` java
.toList()
.blockingGet();
```

La diferencia es:

``` text
Bloquear cada worker esperando cada HTTP
                ❌

Esperar en main al resultado global del experimento
                ✅ aceptable para este laboratorio
```

------------------------------------------------------------------------

## 15. Qué esperamos demostrar con los logs

### V1

Pool de 2 threads y 6 tareas:

``` text
Thread 1 → Task 1 → HTTP → BLOQUEADO
Thread 2 → Task 2 → HTTP → BLOQUEADO

Task 3 → espera
Task 4 → espera
Task 5 → espera
Task 6 → espera
```

Cuando un thread termina:

``` text
Thread 1
   ↓
Task 1 END
   ↓
Task 3 puede comenzar
```

### V2

Esperamos poder iniciar rápidamente múltiples solicitudes:

``` text
[EMIT] Task 1
[HTTP-SUBMIT] Task 1

[EMIT] Task 2
[HTTP-SUBMIT] Task 2

[EMIT] Task 3
[HTTP-SUBMIT] Task 3

...
```

sin mantener un worker dedicado bloqueado durante toda la espera de cada
respuesta.

------------------------------------------------------------------------

## 16. Resumen final

``` text
V1
RxJava
  +
Apache HttpClient
  +
execute()
  ↓
BLOCKING
  ↓
un thread queda ocupado esperando
```

``` text
V2
RxJava
  +
JDK HttpClient
  +
sendAsync()
  ↓
NON-BLOCKING / ASYNC
  ↓
CompletionStage
  ↓
Single<ApiResponse>
```

### Mnemotecnia general

``` text
TASK      = trabajo
THREAD    = ejecuta el trabajo
POOL      = conjunto limitado de threads
SCHEDULER = decide dónde agendar trabajo
execute() = llamo y espero
sendAsync = llamo y me avisas
```

### Inyección

``` text
@RequiredArgsConstructor
        ↓
dependencias requeridas
        ↓
constructor generado por Lombok
        ↓
AppV2 las crea y conecta
```

### Idea principal del laboratorio

> **RxJava por sí mismo no convierte una operación bloqueante en no
> bloqueante.**

En V1 RxJava agenda una operación que sigue siendo bloqueante.

En V2 utilizamos una API HTTP asíncrona (`sendAsync`) y adaptamos su
`CompletionStage` a RxJava mediante `Single.fromCompletionStage()`.
