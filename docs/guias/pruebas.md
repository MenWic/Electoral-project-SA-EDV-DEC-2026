# Pruebas

## 1. Qué prueba cada tipo
| Tipo | Qué cubre | Herramientas | Dónde |
|---|---|---|---|
| Unitaria de dominio | reglas, transiciones, plazos, value objects | JUnit 5 + AssertJ, sin Spring | mismo paquete que la clase, en `src/test` |
| Unitaria de UseCase | orquestación: qué guarda, qué publica, qué excepción lanza | dobles escritos a mano (fakes), sin Spring | `usecases/<caso>/core` |
| API | forma del Request (400), 401, 403, códigos y Problem Details | `@WebMvcTest(<X>Endpoint.class)`, UseCase con `@MockitoBean`, `TestTokens` | `usecases/<caso>/http` |
| Integración | transacciones, restricciones con nombre, concurrencia, reacciones | `@SpringBootTest` + `@Import(TestcontainersConfiguration.class)` + MockMvc o `JdbcClient` | `usecases/<caso>` o `infrastructure/persistence` |
| Adaptador HTTP | traducción de respuestas, tiempos, reintentos, circuito | `HttpServer` local con puerto dinámico | `infrastructure/http` |
| Mensajería | Outbox, evento repetido, orden | Testcontainers con PostgreSQL y RabbitMQ | `shared/messaging` o `infrastructure/messaging` |
| Arquitectura | capas, módulos, ciclos | ArchUnit (`ArchitectureTest`), una copia por servicio | raíz |

## 2. Reglas
- Pruebas con intención y escritas como lo haría un dev a mano: una situación, una acción, una verificación.
  Sintaxis común (JUnit, AssertJ), sin utilidades ingeniosas ni capas de abstracción para "ahorrar" líneas.
  Se prueba lo que importa (reglas, errores esperados, concurrencia); no cada getter ni cada rama trivial.
- Cada prueba verifica **un resultado o efecto** concreto (lo guardado, lo publicado, el estado, el código HTTP y el `detail`). Nada de pruebas que solo ejecutan código.
- Nombre del método en inglés que describe el comportamiento: `rejectsEnrollmentWhenNoSeatsAreLeft()`. Estructura dada / cuando / entonces separada por líneas en blanco.
- Unitarias: **fakes a mano** (`FakePartyRepository`, `RecordingEventPublisher`) como clases internas privadas; Mockito solo cuando un fake sea más largo que la prueba.
- Tiempo controlado con `Clock.fixed(...)`; nunca `Instant.now()` en pruebas.
- Integración: sin `@Transactional` en la clase (oculta los commits y los listeners AFTER_COMMIT). Datos únicos por prueba (códigos o CUI distintos) para no depender del orden.
- RENAP, correo y almacenamiento se sustituyen por dobles **solo en pruebas** (`@TestConfiguration` o `@MockitoBean` del puerto).
- Una violación de restricción se prueba **por su nombre** (`uk_parties_name`), saltándose el código cuando haga falta (`JdbcClient` directo).

## 3. Plantilla de concurrencia
```java
@Test
void allocatesExactlyTheAvailableSeatsUnderConcurrentRequests() throws Exception {
    var election = givenProgrammedElectionWithSeats(10);
    var citizens = givenCitizens(50);
    var start = new CountDownLatch(1);

    try (var pool = Executors.newFixedThreadPool(16)) {
        var results = citizens.stream()
                .map(c -> pool.submit(() -> { start.await(); return enroll(election, c); }))
                .toList();
        start.countDown();
        var statuses = results.stream().map(this::statusOf).toList();

        assertThat(statuses).filteredOn(s -> s == 201).hasSize(10);
        assertThat(statuses).filteredOn(s -> s == 422).hasSize(40);
    }
    assertThat(occupiedSeats(election)).isEqualTo(10);
}
```
Las tres pruebas obligatorias del Proyecto 1 se conservan: 50 solicitudes → 10 lugares (ahora sobre la reserva, en el
monolito); 10 votos del mismo ciudadano → 1 participación y 1 papeleta; unicidad de nombre o siglas por restricción.

## 4. Entre servicios (pruebas que no se recortan)
| Qué se prueba | Resultado que se verifica |
|---|---|
| **SAGA compensada** (obligatoria): falla el registro después de reservar | Lugar libre y SAGA `COMPENSADA` |
| Reserva sin respuesta | 504, `COMPENSANDO` y luego `COMPENSADA`; nunca `FALLIDA` |
| Reservar dos veces con el mismo id, también a la vez | Un solo lugar ocupado y la misma mesa en ambas respuestas |
| Reservas simultáneas en un municipio con varias mesas | Se llenan todas sin excederse, sin interbloqueos y sin un 422 mientras quede lugar |
| Liberar dos veces, y liberar antes de que llegue la reserva | Se libera un solo lugar; la reserva tardía se rechaza |
| **Evento repetido** (obligatoria) | Un solo efecto: un correo, una fila en el padrón local |
| RabbitMQ caído | El trámite se confirma y el evento sale al volver |
| `EleccionAbierta` antes que `EleccionProgramada` | La papeleta se guarda y el estado no retrocede |
| **Destino lento o circuito abierto** (obligatoria) | Problem Details con 503 o 504; con el circuito abierto, el destino no recibe la llamada |
| Voto simultáneo al cierre | El escrutinio cuenta exactamente los votos confirmados |
| Seguridad de cada servicio, sin Gateway | Sin token 401; rol equivocado 403; token de usuario en `/internal` 403; token `SERVICE` en rutas de usuario 403 |

Cada servicio se prueba solo, con el otro simulado. El recorrido completo lo cubre la colección de Postman a través del
Gateway, que espera a que el evento llegue en lugar de suponer que ya llegó.

## 5. Privacidad del voto (pruebas que no se recortan)
- Esquema: `information_schema` no muestra en `cast_ballots` ni `ballot_selections` columnas de ciudadano, mesa ni tiempo.
- Logs: `OutputCaptureExtension` al votar no contiene el CUI, el id de cuenta, el id de papeleta ni la ruta de votar.
- Eventos: después de votar, `outbox_events` no tiene filas nuevas.
- Respuesta: el 201 del voto no trae `Location` ni id.

## 6. Cobertura
En cada servicio, JaCoCo ≥ 50 % de líneas en `domain` y `usecases/*/core` (`./mvnw verify` falla si baja). Se llega con unitarias
de dominio y de UseCase, no con pruebas de getters.
Al cerrar una entrega se copia `target/site/jacoco` a `docs/cobertura` (sin `jacoco.xml` ni `jacoco.csv`): el
enunciado pide el reporte dentro del repositorio. Entre entregas no se actualiza.

## 7. Cómo correr
Dentro de la carpeta del servicio, y solo en los servicios que cambiaron.
- Todo: `./mvnw verify` (Docker encendido).
- Una clase: `./mvnw -Dtest=RegisterPartyUseCaseTests test`.
- Tras un fallo, se vuelve a correr solo lo que falló mientras se corrige.

## 8. Integraciones externas
Las pruebas funcionales usan `TestcontainersConfiguration` y su registro civil de prueba. Para comprobar el cableado de producción, `RealRegistryContextTests` importa únicamente su propia base PostgreSQL y comprueba ambos adaptadores. Las pruebas del protocolo usan `HttpServer` en loopback con puerto dinámico, sin credenciales reales ni contexto Spring.
