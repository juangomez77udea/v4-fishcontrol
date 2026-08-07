# msvc-ponds · Gestión de Estanques Piscícolas — Plan

_Cómo se implementa lo descrito en `spec.md`._

## Enfoque

Se construye un microservicio Spring Boot 3.x independiente que sigue exactamente la misma estructura de paquetes y convenciones del proyecto (`config`, `controller`, `dto`, `entity`, `exception`, `mapper`, `repository`, `service/impl`). La integración con `msvc-batches` se encapsula en un paquete `client/` usando `RestClient` (Spring 6.1+, síncrono), propagando el JWT del `SecurityContextHolder` en cada llamada saliente. La lógica de negocio compleja (traslados, mortalidad) reside íntegramente en `PondServiceImpl`, manteniendo el controlador delgado.

## Implementación

### 1 — Configuración del proyecto

- **`pom.xml`** — Agregar dependencias: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `postgresql`, `spring-boot-starter-oauth2-resource-server`, `spring-boot-starter-security`, `spring-boot-starter-validation`, `spring-cloud-starter-netflix-eureka-client`, `lombok`. Spring Boot `3.3.0`, Spring Cloud `2023.0.2`, Java 17.
- **`application.properties`** — Configurar puerto `8008`, datasource `fishcontrol_ponds`, Eureka, issuer/audience Auth0 y la propiedad `msvc.batches.url=http://localhost:8007`.
- **`MsvcPondsApplication.java`** — Añadir `@EnableDiscoveryClient`.

### 2 — Seguridad

- **`config/SecurityConfig.java`** — Deshabilitar CSRF, proteger todos los endpoints con `authenticated()`, configurar `JwtDecoder` con validación de `issuer` y `audience` leídos desde `application.properties`. Patrón idéntico al de `msvc-batches`.

### 3 — Modelo de dominio

- **`entity/PondType.java`** — Enum: `ALEVINAJE`, `DEDINAGE`, `ENGORDE`.
- **`entity/PondStatus.java`** — Enum: `AVAILABLE`, `OCCUPIED`.
- **`entity/Pond.java`** — Entidad JPA con campos: `id`, `poundType`, `batchId`, `animalCount`, `entryDate`, `status`, `transferDate`, `transferTargetPoundId`. Hook `@PrePersist` inicializa `status = AVAILABLE` y `animalCount = 0`.

### 4 — Acceso a datos

- **`repository/PoundRepository.java`** — `JpaRepository<Pound, Long>` con métodos derivados: `findByBatchId`, `findByStatus`, `findByPoundType`, `findByPoundTypeAndStatus`, `existsByIdAndBatchId`, `existsByIdAndStatus`.

### 5 — DTOs

- **`dto/PoundRequestDto.java`** — Solo campo `poundType` con `@NotNull`.
- **`dto/PoundResponseDto.java`** — Todos los campos de la entidad.
- **`dto/AssignBatchDto.java`** _(archivo nuevo)_ — `batchId` (`@NotNull`), `animalCount` (`@Min(1)`), `entryDate` (`@PastOrPresent`).
- **`dto/TransferRequestDto.java`** — `targetPoundId` (`@NotNull`), `transferDate` (`@PastOrPresent`), `animalCount` (`@Min(1)`).
- **`dto/MortalityReportDto.java`** _(archivo nuevo)_ — `deadCount` (`@NotNull`, `@Min(1)`).

### 6 — Mapper

- **`mapper/PoundMapper.java`** — `@Component` con `toEntity(PoundRequestDto)` y `toResponseDto(Pound)`.

### 7 — Cliente HTTP hacia msvc-batches

- **`config/BatchesClientConfig.java`** _(archivo nuevo)_ — `@Bean` de `RestClient` con `baseUrl` de `${msvc.batches.url}`.
- **`client/BatchesClient.java`** _(archivo nuevo)_ — `@Component` con dos métodos:
  - `existsBatch(Long batchId): boolean` → `GET /api/batches/{id}`, retorna `true` si 200, `false` si 404.
  - `applyMortality(Long batchId, Integer deadCount): void` → `PATCH /api/batches/{id}/mortality` con body `{ "deadCount": N }`.
  - Ambos métodos extraen el token del `SecurityContextHolder` y lo agregan como header `Authorization: Bearer <token>`.
  - Si hay error de red, lanzan una excepción de dominio que el handler mapea a `503`.

### 8 — Capa de servicio

- **`service/pondservice.java`** — Interfaz con métodos: `createPound`, `getAllponds`, `getPoundById`, `assignBatchToPound`, `transferAnimals`, `reportMortality`, `deletePound`, `getpondsByBatch`.
- **`service/impl/pondserviceImpl.java`** — Implementación con `@Transactional`. Aplica las reglas de negocio:
  - **RN-01:** Verificar `status == AVAILABLE` antes de asignar.
  - **RN-02:** Llamar a `BatchesClient.existsBatch()` antes de asignar.
  - **RN-03:** Permitir mismo `batchId` en varios estanques.
  - **RN-04:** Traslado — validar origen ocupado, cantidad suficiente, destino compatible; actualizar ambos estanques; limpiar origen si queda en 0; registrar `transferDate`/`transferTargetPoundId`.
  - **RN-05:** Mortalidad — validar estanque ocupado, cantidad suficiente; descontar; llamar `BatchesClient.applyMortality()`; limpiar si queda en 0.
  - **RN-06:** Eliminar — solo si `status == AVAILABLE`.
  - **RN-07:** No borrar `transferDate`/`transferTargetPoundId` al vaciar.

### 9 — Manejo de excepciones

- **`exception/PoundNotFoundException.java`** — `RuntimeException`, mapea a `404`.
- **`exception/PoundOccupiedException.java`** — `RuntimeException`, mapea a `409`.
- **`exception/InvalidTransferException.java`** — `RuntimeException`, mapea a `422`.
- **`exception/ErrorResponse.java`** — DTO con `status`, `error`, `message`, `timestamp`, `path`.
- **`exception/GlobalExceptionHandler.java`** — `@RestControllerAdvice` que maneja las excepciones anteriores más `MethodArgumentNotValidException` (`400`) y `Exception` genérica (`500`). Los errores de red hacia `msvc-batches` se capturan en `BatchesClient` y se relanzar como excepción de dominio que el handler mapea a `503`.

### 10 — Controlador

- **`controller/PoundController.java`** — `@RestController` en `/api/ponds`. Expone los 8 endpoints de la sección de resumen. El controlador delega toda la lógica al servicio; no contiene reglas de negocio.

## Decisiones

- **`RestClient` en lugar de `FeignClient` o `WebClient`** — `RestClient` es la API síncrona moderna de Spring 6.1+, incluida en `spring-boot-starter-web` sin dependencias adicionales. `FeignClient` requiere Spring Cloud OpenFeign (dependencia extra); `WebClient` requiere `spring-boot-starter-webflux` y paradigma reactivo innecesario para este caso.
- **JWT propagado manualmente desde `SecurityContextHolder`** — En esta versión no existe un mecanismo de service account entre microservicios. Propagar el token del usuario es la solución más simple y segura sin añadir infraestructura. Se descartó un interceptor global de `RestClient` para evitar acoplar la configuración de seguridad a todos los beans HTTP futuros.
- **FK lógica (no física) hacia `msvc-batches`** — `batchId` es un `Long` en la entidad, no una FK de base de datos. Respetar los límites de cada microservicio y evitar acoplamiento entre bases de datos es un principio del proyecto.
- **Mapper manual en lugar de MapStruct** — Consistencia con `msvc-batches` que ya usa mapper manual. MapStruct añade complejidad de procesador de anotaciones sin beneficio proporcional en este dominio.
- **Limpiar `batchId`/`entryDate` al llegar a 0 animales, pero conservar `transferDate`/`transferTargetPoundId`** — Los primeros son datos de ocupación activa; los segundos son historial. Mezclarlos generaría confusión en reportes futuros.

## Riesgos

- **`msvc-batches` no disponible al asignar o reportar mortalidad** — Se mitiga capturando la excepción de red en `BatchesClient` y respondiendo `503` con mensaje descriptivo, en lugar de dejar que Spring propague un `500` sin contexto.
- **Race condition al asignar el mismo estanque desde dos requests simultáneos** — Se mitiga anotando `assignBatchToPound` con `@Transactional` y usando el nivel de aislamiento por defecto de PostgreSQL (Read Committed), que protege contra escrituras sucias. Para alta concurrencia futura, considerar `SELECT FOR UPDATE` sobre el registro del estanque.
- **Token expirado entre el request entrante y la llamada a `msvc-batches`** — Riesgo bajo porque ambas llamadas ocurren en el mismo thread síncrono en milisegundos. No se mitiga en esta versión; se diferirá a la implementación de service accounts.
- **Inconsistencia si `msvc-batches` rechaza la mortalidad** — Si el `PATCH /mortality` falla después de que ya se descontó el `animalCount` local, el estanque queda desincronizado. Se mitiga llamando a `BatchesClient.applyMortality()` **antes** de persistir el cambio local; si falla, la transacción se revierte con `@Transactional`.
