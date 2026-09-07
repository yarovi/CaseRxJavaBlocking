# Logging en Java: Lombok + SLF4J + Logback

## 1. Objetivo

Este documento resume cómo se conectan **Lombok**, **SLF4J** y
**Logback** en una aplicación Java, y cómo se controla el nivel de logs
mediante `logback.xml`.

La idea principal es:

> `@Slf4j` crea el logger, SLF4J define el contrato, Logback ejecuta el
> logging y `logback.xml` configura su comportamiento.

------------------------------------------------------------------------

## 2. Las cuatro piezas

``` text
@Slf4j
   │
   ▼
Lombok
"me evita escribir manualmente el logger"
   │
   ▼
SLF4J
"define la API/contrato de logging"
   │
   ▼
Logback
"implementa realmente el logging"
   │
   ▼
logback.xml
"configura nivel, formato y destino"
```

### Mnemotecnia

``` text
@Slf4j = crea
SLF4J   = contrato
Logback = ejecuta
XML     = configura
```

------------------------------------------------------------------------

## 3. ¿Qué hace realmente `@Slf4j`?

Cuando escribimos:

``` java
@Slf4j
public class App {

    public static void main(String[] args) {
        log.info("Hola");
    }
}
```

Lombok genera conceptualmente algo equivalente a:

``` java
public class App {

    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(App.class);

    public static void main(String[] args) {
        log.info("Hola");
    }
}
```

Por eso no necesitamos crear manualmente:

``` java
LoggerFactory.getLogger(App.class);
```

`@Slf4j` lo hace por nosotros durante la compilación.

------------------------------------------------------------------------

## 4. Responsabilidad de cada dependencia

### Lombok

Ejemplo Maven:

``` xml
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <version>1.18.46</version>
    <scope>provided</scope>
</dependency>
```

Nos permite utilizar:

``` java
@Slf4j
```

y evita escribir manualmente el campo `Logger`.

### SLF4J

``` xml
<dependency>
    <groupId>org.slf4j</groupId>
    <artifactId>slf4j-api</artifactId>
    <version>2.0.9</version>
</dependency>
```

SLF4J es una **fachada/API de logging**.

Proporciona conceptos como:

``` java
Logger
LoggerFactory
log.debug(...)
log.info(...)
log.warn(...)
log.error(...)
```

SLF4J define **cómo nuestro código habla con un sistema de logging**,
pero necesitamos una implementación concreta que procese los mensajes.

### Logback

``` xml
<dependency>
    <groupId>ch.qos.logback</groupId>
    <artifactId>logback-classic</artifactId>
    <version>1.5.18</version>
</dependency>
```

Logback es la implementación concreta.

Se encarga de decidir:

-   qué mensajes mostrar;
-   dónde escribirlos;
-   cómo formatearlos;
-   qué nivel mínimo aceptar;
-   si escribir en consola o archivos.

`logback-classic` ya depende de SLF4J transitivamente. Mantener
`slf4j-api` explícito puede ser útil para visualizar claramente la
arquitectura y controlar versiones, pero conviene verificar que las
versiones sean compatibles.

------------------------------------------------------------------------

## 5. ¿Cómo encuentra Logback el XML?

Normalmente colocamos:

``` text
src/
└── main/
    └── resources/
        └── logback.xml
```

`src/main/resources` termina en el **classpath** de la aplicación.

Logback busca automáticamente su archivo de configuración en el
classpath, por lo que no necesitamos escribir:

``` java
new Logback(...);
```

ni cargar manualmente `logback.xml`.

Ejemplo:

``` xml
<?xml version="1.0" encoding="UTF-8"?>

<configuration>

    <appender name="CONSOLE"
              class="ch.qos.logback.core.ConsoleAppender">

        <encoder>
            <pattern>%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>

    </appender>

    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
    </root>

</configuration>
```

------------------------------------------------------------------------

## 6. Niveles de logging

Orden aproximado de menor a mayor severidad:

``` text
TRACE → DEBUG → INFO → WARN → ERROR
```

Si configuramos:

``` xml
<root level="WARN">
```

significa:

> Mostrar `WARN` y mensajes de mayor severidad.

Por tanto:

``` text
TRACE   ❌
DEBUG   ❌
INFO    ❌
WARN    ✅
ERROR   ✅
```

Ejemplo:

``` java
log.debug("1 - Soy DEBUG");
log.info("2 - Soy INFO");
log.warn("3 - Soy WARN");
log.error("4 - Soy ERROR");
```

Con:

``` xml
<root level="WARN">
```

la consola mostrará solamente:

``` text
3 - Soy WARN
4 - Soy ERROR
```

### Tabla rápida

Nivel configurado     TRACE   DEBUG   INFO   WARN   ERROR
  ------------------- ------- ------- ------ ------ -------
TRACE                    ✅      ✅     ✅     ✅      ✅
DEBUG                    ❌      ✅     ✅     ✅      ✅
INFO                     ❌      ❌     ✅     ✅      ✅
WARN                     ❌      ❌     ❌     ✅      ✅
ERROR                    ❌      ❌     ❌     ❌      ✅

------------------------------------------------------------------------

## 7. `application.properties` no configura Logback automáticamente

Podemos tener:

``` properties
log.level=DEBUG
```

y leerlo:

``` java
String value = properties.getProperty("log.level");
```

Esto solamente produce:

``` text
"DEBUG"
```

Si utilizamos Logback:

``` java
Level level = Level.toLevel(value);
```

hacemos una conversión:

``` text
"DEBUG"          Level.DEBUG
 String     →    objeto Level
```

Pero esto **todavía no cambia la configuración activa de Logback**.

### Regla importante

``` text
Leer configuración ≠ aplicar configuración
```

------------------------------------------------------------------------

## 8. Configuración declarativa vs programática

### Opción A --- declarativa

La más simple para nuestro laboratorio:

``` xml
<root level="DEBUG">
```

Logback toma el nivel directamente desde `logback.xml`.

No necesitamos escribir código Java adicional.

### Opción B --- programática

Si queremos cambiar el nivel durante la ejecución:

``` java
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;

Logger rootLogger =
        (Logger) LoggerFactory.getLogger(
                Logger.ROOT_LOGGER_NAME
        );

rootLogger.setLevel(Level.DEBUG);
```

En este caso estamos modificando explícitamente el logger raíz de
Logback.

El flujo sería:

``` text
application.properties
log.level=DEBUG
        │
        ▼
ConfigLoader
        │
        │ getProperty()
        ▼
     "DEBUG"
        │
        │ Level.toLevel()
        ▼
   Level.DEBUG
        │
        │ rootLogger.setLevel()
        ▼
      Logback
        │
        ▼
Nivel activo = DEBUG
```

Este código **no es necesario para usar Logback**. Solo es necesario si
queremos modificar programáticamente su nivel.

------------------------------------------------------------------------

## 9. ¿Qué es el `root` logger?

Cuando configuramos:

``` xml
<root level="INFO">
    <appender-ref ref="CONSOLE"/>
</root>
```

estamos configurando el logger raíz.

Puede verse conceptualmente como:

``` text
ROOT
 ├── org.example.App
 ├── org.example.HttpApiClient
 ├── org.example.RxJavaExecutor
 └── otros loggers
```

Si no existe una configuración más específica para una clase o paquete,
los loggers heredan la configuración aplicable desde el `root`.

------------------------------------------------------------------------

## 10. ¿Qué es un `appender`?

Un `appender` responde principalmente:

> ¿A dónde envío el mensaje?

Por ejemplo:

``` xml
<appender name="CONSOLE"
          class="ch.qos.logback.core.ConsoleAppender">
```

significa que los mensajes se escribirán en consola.

Después conectamos el `root` con ese destino:

``` xml
<root level="INFO">
    <appender-ref ref="CONSOLE"/>
</root>
```

Conceptualmente:

``` text
log.info(...)
     │
     ▼
SLF4J
     │
     ▼
Logback
     │
     ├── ¿supera el nivel configurado?
     │
     ▼
Appender CONSOLE
     │
     ▼
Consola
```

------------------------------------------------------------------------

## 11. El patrón y nuestro laboratorio RxJava

Para analizar concurrencia resulta especialmente útil:

``` xml
<pattern>
    %d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n
</pattern>
```

Partes importantes:

``` text
%d       → fecha/hora
%thread  → nombre del thread
%level   → INFO, WARN, ERROR...
%logger  → clase/logger
%msg     → mensaje
%n       → salto de línea
```

Podríamos obtener:

``` text
14:20:01.100 [pool-1-thread-1] INFO HttpApiClient - Task 1 entra
14:20:01.101 [pool-1-thread-2] INFO HttpApiClient - Task 2 entra
14:20:04.120 [pool-1-thread-1] INFO HttpApiClient - Task 1 sale
```

`[%thread]` es fundamental en `CaseRxJavaBlocking` porque permite
observar qué threads están ejecutando las llamadas HTTP bloqueantes.

------------------------------------------------------------------------

## 12. Relación con `HttpApiClient`

Nuestro cliente contiene una operación bloqueante similar a:

``` java
try (CloseableHttpResponse response = httpClient.execute(request)) {
    // ...
}
```

El thread que ejecuta `httpClient.execute(request)` espera la respuesta
HTTP.

Los logs permiten observar:

``` java
log.info("[ENTRA API] thread={}", Thread.currentThread().getName());

// llamada bloqueante

log.info("[SALE API] thread={}", Thread.currentThread().getName());
```

Con un pool de dos threads:

``` text
pool-1-thread-1 ─── HTTP / BLOQUEADO ───► respuesta
pool-1-thread-2 ─── HTTP / BLOQUEADO ───► respuesta

Task 3 ──► espera worker disponible
Task 4 ──► espera worker disponible
```

Esto permite visualizar que RxJava no transforma automáticamente una
operación HTTP bloqueante en I/O no bloqueante.

------------------------------------------------------------------------

## 13. Resumen para recordar

``` text
Código Java
   │
   │ @Slf4j
   ▼
Lombok
   │
   │ genera LoggerFactory.getLogger(...)
   ▼
SLF4J
   │
   │ API / fachada
   ▼
Logback
   │
   │ implementación
   ▼
logback.xml
   │
   ├── nivel
   ├── formato
   └── destino
   ▼
Consola / archivo
```

### Cinco reglas clave

1.  `@Slf4j` evita crear manualmente el `Logger`.
2.  SLF4J es la fachada, no la configuración concreta.
3.  Logback es una implementación de logging para SLF4J.
4.  `logback.xml` configura el comportamiento de Logback.
5.  Leer `"DEBUG"` desde un `.properties` no modifica Logback hasta que
    esa configuración sea aplicada.

### Mnemotecnia final

``` text
LOMBOK  → CREA
SLF4J   → CONTRATO
LOGBACK → EJECUTA
XML     → CONFIGURA
```
