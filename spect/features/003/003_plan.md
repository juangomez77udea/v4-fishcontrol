# 003 · Registros Diarios de Estanques (`msvc-pond-registers`) — Plan

_Cómo se implementa lo descrito en `spec.md`._

## Enfoque

Se construye un microservicio Spring Boot 3.x independiente que sigue la misma estructura de paquetes del proyecto (`config`, `controller`, `dto`, `entity`, `exception`, `mapper`, `repository`, `service/impl`). La integración con `msvc-ponds` se encapsula en un paquete `client/` usando `RestClient` (Spring 6.1+, síncrono), propagando el JWT del `SecurityContextHolder` en cada llamada saliente. Toda la lógica de negocio (validar estanque activo, precargar etapa, calcular biomasa) reside en `PondRegisterServiceImpl`, manteniendo el controlador delgado.

---

## Implementación

### 1 — Configuración del proyecto

- **`pom.xml`** — Dependencias: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `postgresql`, `spring-boot-starter-oauth2-resource-server`, `spring-boot-starter-security`, `spring-boot-starter-validation`, `spring-cloud-starter-netflix-eureka-client`, `lombok`. Spring Boot `3.3.x`, Spring Cloud `2023.0.x`, Java 17.
- **`application.properties`** — Configurar:
  ```properties
  spring.application.name=msvc-pond-registers
  server.port=8009

  spring.datasource.url=jdbc:postgresql://localhost:5432/fishcontrol_pond_registers
  spring.datasource.username=postgres
  spring.datasource.password=juan123
  spring.datasource.driver-class-name=org.postgresql.Driver

  spring.jpa.hibernate.ddl-auto=update
  spring.jpa.show-sql=true
  spring.jpa.properties.hibernate.format_sql=true
  spring.jpa.open-in-view=false

  eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
  eureka.instance.prefer-ip-address=true

  spring.security.oauth2.resourceserver.jwt.issuer-uri=https://dev-hm12uhbhs40qqih3.us.auth0.com/
  spring.security.oauth2.resourceserver.jwt.audiences=https://fishcontrol-api

  msvc.ponds.url=http://localhost:8008

  logging.level.org.springframework.security=DEBUG
  logging.level.com.jcgj.fishControl=DEBUG
  ```
- **`MsvcPondRegistersApplication.java`** — `@SpringBootApplication` + `@EnableDiscoveryClient`.
- **`pom.xml` — compilador** — Añadir `<parameters>true</parameters>` en `maven-compiler-plugin` para evitar el error de reflexión con `@PathVariable`.

### 2 — Seguridad

- **`config/SecurityConfig.java`** — Deshabilitar CSRF, proteger todos los endpoints con `authenticated()`, configurar `JwtDecoder` con validación de `issuer` y `audience`. Patrón idéntico a `msvc-ponds` y `msvc-batches`.

### 3 — Cliente HTTP hacia msvc-ponds

- **`config/PondsClientConfig.java`** — `@Bean` de `RestClient` con `baseUrl` desde `${msvc.ponds.url}`.
- **`client/PondsClient.java`** — `@Component` con tres métodos:

  | Método | HTTP | Endpoint en msvc-ponds | Propósito |
  |---|---|---|---|
  | `getPond(Long pondId): PondResponseDto` | `GET` | `/api/ponds/{id}` | Verificar existencia, obtener `status`, `stage` y `animalCount` |
  | `getPondsByBatch(Long batchId): List<PondResponseDto>` | `GET` | `/api/ponds/batch/{batchId}` | Uso futuro para reportes |

  - Propaga el JWT del `SecurityContextHolder` en cada llamada.
  - Si hay error de red → lanza `PondsServiceUnavailableException` (mapea a `503`).

- **`dto/PondResponseDto.java`** (en paquete `client/dto/`) — Espejo del DTO de `msvc-ponds`:
  ```java
  public class PondResponseDto {
      private Long id;
      private String pondType;   // ALEVINAJE, LEVANTE, ENGORDE
      private Long batchId;
      private Integer animalCount;
      private LocalDate entryDate;
      private String status;     // AVAILABLE, OCCUPIED
      private LocalDate transferDate;
      private Long transferTargetPondId;
  }
  ```

### 4 — Modelo de dominio

- **`entity/ProductionStage.java`** — Enum:
  ```java
  public enum ProductionStage { ALEVINAJE, LEVANTE, ENGORDE }
  ```

- **`entity/PondRegister.java`** — Entidad principal:

  | Campo | Tipo | Columna | Restricciones |
  |---|---|---|---|
  | `id` | `Long` | `id` | PK, auto-increment |
  | `pondId` | `Long` | `pond_id` | NOT NULL |
  | `stage` | `ProductionStage` | `stage` | NOT NULL, EnumType.STRING |
  | `date` | `LocalDate` | `date` | NOT NULL |
  | `mortality` | `Integer` | `mortality` | NOT NULL, ≥ 0 |
  | `foodSuppliedGrams` | `Double` | `food_supplied_grams` | NOT NULL, ≥ 0 |
  | `averageWeightGrams` | `Double` | `average_weight_grams` | NULLABLE |
  | `calculatedBiomassKg` | `Double` | `calculated_biomass_kg` | NULLABLE |

### 5 — Repositorio

- **`repository/PondRegisterRepository.java`** — `JpaRepository<PondRegister, Long>` con:
  ```java
  List<PondRegister> findByPondIdOrderByDateAsc(Long pondId);
  List<PondRegister> findByPondIdAndDateBetweenOrderByDateAsc(Long pondId, LocalDate from, LocalDate to);
  boolean existsByPondIdAndDate(Long pondId, LocalDate date);
  ```

### 6 — DTOs

- **`dto/PondRegisterRequestDto.java`** — Campos con validaciones:
  ```java
  @NotNull Long pondId
  @NotNull @PastOrPresent LocalDate date
  @NotNull @Min(0) Integer mortality
  @NotNull @DecimalMin("0.0") Double foodSuppliedGrams
  ```

- **`dto/WeightUpdateDto.java`** — Un campo:
  ```java
  @NotNull @DecimalMin(value = "0.0", inclusive = false) Double averageWeightGrams
  ```

- **`dto/PondRegisterResponseDto.java`** — Todos los campos de la entidad.

- **`dto/DateRangeFilter.java`** — Parámetros opcionales de consulta:
  ```java
  @RequestParam Long pondId          // obligatorio
  @RequestParam(required=false) LocalDate from
  @RequestParam(required=false) LocalDate to
  ```

### 7 — Mapper

- **`mapper/PondRegisterMapper.java`** — `@Component`:
  - `toEntity(PondRegisterRequestDto dto, ProductionStage stage) → PondRegister`
  - `toResponseDto(PondRegister entity) → PondRegisterResponseDto`

### 8 — Capa de servicio

- **`service/PondRegisterService.java`** — Interfaz con métodos:
  ```java
  PondRegisterResponseDto createDailyRegister(PondRegisterRequestDto dto);
  PondRegisterResponseDto updateWeight(Long id, WeightUpdateDto dto);
  List<PondRegisterResponseDto> getRegistersByPond(Long pondId, LocalDate from, LocalDate to);
  PondRegisterResponseDto getRegisterById(Long id);
  void deleteRegister(Long id);
  ```

- **`service/impl/PondRegisterServiceImpl.java`** — Implementación con `@Transactional`. Reglas de negocio:

  **`createDailyRegister`:**
  1. Llamar `PondsClient.getPond(pondId)`.
  2. Si responde `404` → lanzar `PondNotFoundException`.
  3. Si `status == AVAILABLE` → lanzar `PondEmptyException`.
  4. Mapear `pondType` de `msvc-ponds` a `ProductionStage` local.
  5. Construir entidad con el `stage` precargado y persistir.

  **`updateWeight`:**
  1. Buscar registro o lanzar `PondRegisterNotFoundException`.
  2. Validar `averageWeightGrams > 0`.
  3. Llamar `PondsClient.getPond(register.getPondId())` para obtener `animalCount` en tiempo real.
  4. Si `animalCount == 0` → lanzar `NoBiomassCalculationException`.
  5. Calcular `biomassKg = (animalCount * averageWeightGrams) / 1000.0`.
  6. Actualizar y persistir.

  **`getRegistersByPond`:**
  1. Validar que `from` no sea posterior a `to` si ambos se proporcionan.
  2. Llamar el método de repositorio correspondiente.

### 9 — Excepciones

| Clase | HTTP | Cuándo |
|---|---|---|
| `PondRegisterNotFoundException` | `404` | Registro no encontrado por ID |
| `PondNotFoundException` | `404` | Estanque no existe en `msvc-ponds` |
| `PondEmptyException` | `422` | Estanque sin lote activo |
| `NoBiomassCalculationException` | `422` | `animalCount == 0` al calcular biomasa |
| `InvalidDateRangeException` | `400` | `from` posterior a `to` |
| `PondsServiceUnavailableException` | `503` | `msvc-ponds` no responde |
| `ErrorResponse` | — | DTO de error estandarizado |
| `GlobalExceptionHandler` | — | `@RestControllerAdvice` para todas las anteriores + `MethodArgumentNotValidException` (`400`) + `Exception` genérica (`500`) |

### 10 — Controlador

- **`controller/PondRegisterController.java`** — `@RestController` en `/api/pond-registers`:

  | Método | URL | Handler |
  |---|---|---|
  | `POST` | `/api/pond-registers` | `createDailyRegister` |
  | `PATCH` | `/api/pond-registers/{id}/weight` | `updateWeight` |
  | `GET` | `/api/pond-registers` | `getRegistersByPond` (params: `pondId`, `from?`, `to?`) |
  | `GET` | `/api/pond-registers/{id}` | `getRegisterById` |
  | `DELETE` | `/api/pond-registers/{id}` | `deleteRegister` |

---

## Plan de Pruebas de Calidad

### QA-01 · Pruebas unitarias de servicio (`PondRegisterServiceImplTest`)

Usar `@ExtendWith(MockitoExtension.class)`. Mockear `PondRegisterRepository` y `PondsClient`.

| Test | Escenario | Verificación |
|---|---|---|
| `createDailyRegister_success` | Estanque OCCUPIED, datos válidos | Se persiste la entidad; `stage` = etapa del mock |
| `createDailyRegister_pondAvailable` | `msvc-ponds` devuelve `status=AVAILABLE` | Lanza `PondEmptyException` |
| `createDailyRegister_pondNotFound` | `PondsClient` lanza `PondNotFoundException` | Lanza `PondNotFoundException` |
| `createDailyRegister_pondsDown` | `PondsClient` lanza `PondsServiceUnavailableException` | Lanza `PondsServiceUnavailableException` |
| `updateWeight_success` | Registro existe, `animalCount=400`, peso `85.5g` | `calculatedBiomassKg = 34.2` |
| `updateWeight_zeroAnimals` | `animalCount=0` desde `msvc-ponds` | Lanza `NoBiomassCalculationException` |
| `updateWeight_negativeWeight` | `averageWeightGrams = -1.0` | Lanza `ConstraintViolationException` o `IllegalArgumentException` |
| `updateWeight_registerNotFound` | ID inexistente | Lanza `PondRegisterNotFoundException` |
| `getRegistersByPond_withRange` | `from` < `to`, hay registros | Devuelve lista filtrada por rango |
| `getRegistersByPond_invalidRange` | `from` posterior a `to` | Lanza `InvalidDateRangeException` |
| `deleteRegister_success` | ID existe | Llama a `repository.delete()` exactamente una vez |
| `deleteRegister_notFound` | ID inexistente | Lanza `PondRegisterNotFoundException` |

### QA-02 · Pruebas unitarias del cliente HTTP (`PondsClientTest`)

| Test | Escenario | Verificación |
|---|---|---|
| `getPond_200` | `msvc-ponds` responde `200` con cuerpo válido | Retorna `PondResponseDto` mapeado |
| `getPond_404` | `msvc-ponds` responde `404` | Lanza `PondNotFoundException` |
| `getPond_networkError` | Timeout / conexión rechazada | Lanza `PondsServiceUnavailableException` |
| `jwtPropagated` | Se hace una llamada a `msvc-ponds` | El header `Authorization` contiene el token del `SecurityContextHolder` |

### QA-03 · Pruebas de integración del controlador (`PondRegisterControllerTest`)

Usar `@WebMvcTest` + `@MockBean` del servicio + `@WithMockUser` (o mock JWT).

| Test | Endpoint | Escenario | HTTP esperado |
|---|---|---|---|
| `POST_createRegister_201` | `POST /api/pond-registers` | Body válido | `201 Created` + body completo |
| `POST_futureDate_400` | `POST /api/pond-registers` | `date` futura | `400 Bad Request` |
| `POST_negativeMortality_400` | `POST /api/pond-registers` | `mortality = -1` | `400 Bad Request` |
| `POST_pondEmpty_422` | `POST /api/pond-registers` | Servicio lanza `PondEmptyException` | `422` con `message` |
| `POST_pondsDown_503` | `POST /api/pond-registers` | Servicio lanza `PondsServiceUnavailableException` | `503` con `message` |
| `PATCH_weight_200` | `PATCH /api/pond-registers/1/weight` | Peso válido | `200 OK` + `calculatedBiomassKg` presente |
| `PATCH_weight_zeroAnimals_422` | `PATCH /api/pond-registers/1/weight` | Servicio lanza `NoBiomassCalculationException` | `422` |
| `GET_byId_200` | `GET /api/pond-registers/1` | Registro existe | `200 OK` |
| `GET_byId_404` | `GET /api/pond-registers/999` | Registro no existe | `404 Not Found` |
| `GET_list_missingPondId_400` | `GET /api/pond-registers` | Sin `pondId` | `400 Bad Request` |
| `GET_list_invalidRange_400` | `GET /api/pond-registers?pondId=1&from=2024-06-01&to=2024-05-01` | `from > to` | `400 Bad Request` |
| `DELETE_204` | `DELETE /api/pond-registers/1` | Registro existe | `204 No Content` |
| `DELETE_404` | `DELETE /api/pond-registers/999` | Registro no existe | `404 Not Found` |
| `noToken_401` | Cualquier endpoint | Sin JWT | `401 Unauthorized` |

### QA-04 · Pruebas manuales en Postman (flujo completo)

Prerequisitos: `msvc-ponds` (:8008) y `msvc-batches` (:8007) corriendo; existir al menos 1 estanque `OCCUPIED` en `msvc-ponds`.

| Paso | Request | Verificación |
|---|---|---|
| 1 | `POST /api/pond-registers` con datos válidos | `201`, campo `stage` coincide con el tipo del estanque en `msvc-ponds` |
| 2 | `GET /api/pond-registers/{id}` | `200`, `averageWeightGrams = null`, `calculatedBiomassKg = null` |
| 3 | `PATCH /api/pond-registers/{id}/weight` con `averageWeightGrams: 90.0` | `200`, `calculatedBiomassKg` = `animalCount × 90 / 1000` |
| 4 | Verificar `animalCount` en `msvc-ponds` para confirmar el valor usado | Coincide con el cálculo manual |
| 5 | `POST` con `date` futura | `400` |
| 6 | `POST` a estanque `AVAILABLE` | `422` |
| 7 | `GET /api/pond-registers?pondId={id}` | Lista todos los registros del estanque |
| 8 | `GET /api/pond-registers?pondId={id}&from=2024-01-01&to=2024-12-31` | Lista filtrada por rango |
| 9 | `DELETE /api/pond-registers/{id}` | `204`, luego `GET /{id}` → `404` |
| 10 | Apagar `msvc-ponds` y `POST` → | `503` con mensaje amigable |

---

## Decisiones

- **`PATCH /{id}/weight` en lugar de incluir el peso en el `POST` inicial** — El pesaje ocurre cada ~15 días, no diariamente. Mezclar ambas operaciones en un solo endpoint forzaría al técnico a enviar `null` en la mayoría de los días, generando ambigüedad sobre si el campo es intencional o un olvido. Endpoints separados hacen cada acción explícita.
- **`stage` precargado desde `msvc-ponds` y no enviado por el cliente** — El cliente no debe elegir la etapa; esa es información del estanque en el momento del registro. Delegarlo al servicio garantiza consistencia y evita que el frontend manipule datos de negocio.
- **`calculatedBiomassKg` persistido en la entidad** — Aunque se podría calcular en tiempo real en cada consulta, persistirlo preserva el snapshot histórico (si `animalCount` cambia mañana por una mortalidad, la biomasa calculada ayer debe seguir siendo la del momento en que se pesó).
- **`RestClient` (síncrono) en lugar de Feign o WebClient** — Consistencia con `msvc-ponds`. Sin overhead reactivo innecesario para este dominio de operación diaria.
- **FK lógica (no física) a `msvc-ponds`** — `pondId` es un `Long`; no hay FK de base de datos entre microservicios. Principio de autonomía de cada servicio.

## Riesgos

- **`msvc-ponds` no disponible al crear un registro** — Mitigado capturando la excepción de red en `PondsClient` y respondiendo `503`, nunca `500`.
- **`animalCount` desfasado en el momento del cálculo de biomasa** — El `animalCount` de `msvc-ponds` se consulta en tiempo real al hacer `PATCH /weight`. Si entre el `POST` diario y el `PATCH` de pesaje ocurre un traslado que cambia el `animalCount`, la biomasa reflejará el estado actual al momento del pesaje, que es el comportamiento correcto. Se documenta este comportamiento.
- **Registro duplicado para el mismo estanque y fecha** — La entidad no tiene constraint único sobre `(pondId, date)` en esta versión para permitir correcciones. Si se decide restricción única, agregar `@UniqueConstraint(columnNames = {"pond_id", "date"})` en la entidad y manejar la `DataIntegrityViolationException` con `409`.
- **Mapeo de `PondType` → `ProductionStage`** — `msvc-ponds` usa `ALEVINAJE`, `DEDINAGE`, `ENGORDE`; este servicio usa `ALEVINAJE`, `LEVANTE`, `ENGORDE`. Verificar que el mapeo en el cliente sea explícito para evitar `IllegalArgumentException` silencioso.
