# 003 · Registros Diarios de Estanques (`msvc-pond-registers`) — Tareas

_Checklist accionable derivada del `plan.md`. Marca `[x]` al completar cada tarea._

## Configuración inicial

- [ ] Crear la base de datos `fishcontrol_pond_registers` en PostgreSQL.
- [ ] Generar el esqueleto Spring Boot con los paquetes: `config`, `controller`, `dto`, `entity`, `exception`, `mapper`, `repository`, `service`, `service/impl`, `client`.
- [ ] Configurar `pom.xml` con todas las dependencias del `plan.md` §1.
- [ ] Añadir `<parameters>true</parameters>` en el `maven-compiler-plugin` del `pom.xml`.
- [ ] Configurar `application.properties` completo (puerto 8009, datasource, Eureka, JWT, `msvc.ponds.url`).
- [ ] Añadir `@EnableDiscoveryClient` a `MsvcPondRegistersApplication.java`.

## Seguridad

- [ ] Implementar `config/SecurityConfig.java` con validación JWT (issuer + audience Auth0). Reutilizar el patrón de `msvc-ponds`.

## Cliente HTTP hacia msvc-ponds

- [ ] Implementar `client/dto/PondResponseDto.java` (espejo del DTO de `msvc-ponds`).
- [ ] Crear `config/PondsClientConfig.java` con el `@Bean` de `RestClient` apuntando a `${msvc.ponds.url}`.
- [ ] Crear `client/PondsClient.java` con el método `getPond(Long pondId)`.
- [ ] Verificar que el JWT se propaga desde el `SecurityContextHolder` en cada llamada.
- [ ] Verificar que un error de red lanza `PondsServiceUnavailableException` (no propaga excepción cruda).

## Modelo de dominio

- [ ] Implementar `entity/ProductionStage.java` con valores `ALEVINAJE`, `LEVANTE`, `ENGORDE`.
- [ ] Implementar `entity/PondRegister.java` con todos los campos y sus anotaciones JPA.
- [ ] Verificar que `averageWeightGrams` y `calculatedBiomassKg` son nullable en la entidad.

## Repositorio

- [ ] Implementar `repository/PondRegisterRepository.java` con los tres métodos de consulta derivados.

## DTOs

- [ ] Implementar `dto/PondRegisterRequestDto.java` con validaciones (`@NotNull`, `@PastOrPresent`, `@Min(0)`, `@DecimalMin("0.0")`).
- [ ] Implementar `dto/WeightUpdateDto.java` con validación `@DecimalMin(value = "0.0", inclusive = false)`.
- [ ] Implementar `dto/PondRegisterResponseDto.java` con todos los campos de la entidad.

## Mapper

- [ ] Implementar `mapper/PondRegisterMapper.java` con `toEntity` (recibe DTO + stage) y `toResponseDto`.

## Excepciones

- [ ] Implementar `exception/PondRegisterNotFoundException.java`.
- [ ] Implementar `exception/PondNotFoundException.java`.
- [ ] Implementar `exception/PondEmptyException.java`.
- [ ] Implementar `exception/NoBiomassCalculationException.java`.
- [ ] Implementar `exception/InvalidDateRangeException.java`.
- [ ] Implementar `exception/PondsServiceUnavailableException.java`.
- [ ] Implementar `exception/ErrorResponse.java` (campos: `status`, `error`, `message`, `timestamp`, `path`).
- [ ] Implementar `exception/GlobalExceptionHandler.java` con handlers para las 6 excepciones + `MethodArgumentNotValidException` (`400`) + `Exception` genérica (`500`).

## Capa de servicio

- [ ] Declarar la interfaz `service/PondRegisterService.java` con los 5 métodos.
- [ ] Implementar `service/impl/PondRegisterServiceImpl.java`:
  - [ ] `createDailyRegister` — llamar a `PondsClient`, validar estanque activo, precargar `stage`, persistir.
  - [ ] `updateWeight` — buscar registro, consultar `animalCount` desde `PondsClient`, validar > 0, calcular biomasa, persistir.
  - [ ] `getRegistersByPond` — validar rango de fechas, delegar al repositorio.
  - [ ] `getRegisterById` — buscar o lanzar `PondRegisterNotFoundException`.
  - [ ] `deleteRegister` — buscar o lanzar `PondRegisterNotFoundException`, luego eliminar.

## Controlador

- [ ] Implementar `controller/PondRegisterController.java` con los 5 endpoints.
- [ ] Verificar que `GET /api/pond-registers` usa `@RequestParam` para `pondId`, `from` y `to`.

## Pruebas unitarias (QA-01 y QA-02)

- [ ] Crear `PondRegisterServiceImplTest` con los 12 casos del `plan.md` §QA-01.
  - [ ] `createDailyRegister_success`
  - [ ] `createDailyRegister_pondAvailable`
  - [ ] `createDailyRegister_pondNotFound`
  - [ ] `createDailyRegister_pondsDown`
  - [ ] `updateWeight_success` — verificar que `calculatedBiomassKg = (animalCount × weight) / 1000`
  - [ ] `updateWeight_zeroAnimals`
  - [ ] `updateWeight_negativeWeight`
  - [ ] `updateWeight_registerNotFound`
  - [ ] `getRegistersByPond_withRange`
  - [ ] `getRegistersByPond_invalidRange`
  - [ ] `deleteRegister_success`
  - [ ] `deleteRegister_notFound`
- [ ] Crear `PondsClientTest` con los 4 casos del `plan.md` §QA-02.
  - [ ] `getPond_200`
  - [ ] `getPond_404`
  - [ ] `getPond_networkError`
  - [ ] `jwtPropagated`

## Pruebas de integración del controlador (QA-03)

- [ ] Crear `PondRegisterControllerTest` con `@WebMvcTest` + `@MockBean`:
  - [ ] `POST_createRegister_201`
  - [ ] `POST_futureDate_400`
  - [ ] `POST_negativeMortality_400`
  - [ ] `POST_pondEmpty_422`
  - [ ] `POST_pondsDown_503`
  - [ ] `PATCH_weight_200` — verificar que `calculatedBiomassKg` está presente en el body
  - [ ] `PATCH_weight_zeroAnimals_422`
  - [ ] `GET_byId_200`
  - [ ] `GET_byId_404`
  - [ ] `GET_list_missingPondId_400`
  - [ ] `GET_list_invalidRange_400`
  - [ ] `DELETE_204`
  - [ ] `DELETE_404`
  - [ ] `noToken_401` — verificar que sin JWT cualquier endpoint devuelve `401`

## Pruebas manuales en Postman (QA-04)

Prerequisitos: `msvc-ponds` (:8008) y `msvc-batches` (:8007) corriendo; al menos 1 estanque `OCCUPIED`.

- [ ] **Flujo feliz completo:**
  - [ ] `POST /api/pond-registers` con datos válidos → `201`, `stage` precargado correctamente.
  - [ ] `GET /api/pond-registers/{id}` → `averageWeightGrams = null`, `calculatedBiomassKg = null`.
  - [ ] `PATCH /api/pond-registers/{id}/weight` con `averageWeightGrams: 90.0` → `calculatedBiomassKg` correcto.
  - [ ] Verificar manualmente: `calculatedBiomassKg = animalCount × 90.0 / 1000`.
  - [ ] `GET /api/pond-registers?pondId={id}` → lista todos los registros del estanque.
  - [ ] `GET /api/pond-registers?pondId={id}&from=2024-01-01&to=2024-12-31` → lista filtrada.
  - [ ] `DELETE /api/pond-registers/{id}` → `204`; luego `GET /{id}` → `404`.

- [ ] **Pruebas de error:**
  - [ ] `POST` con `date` futura → `400`.
  - [ ] `POST` con `mortality = -1` → `400`.
  - [ ] `POST` con `foodSuppliedGrams = -500` → `400`.
  - [ ] `POST` a estanque `AVAILABLE` (sin lote) → `422`.
  - [ ] `POST` a `pondId` inexistente en `msvc-ponds` → `404`.
  - [ ] `PATCH /weight` con `averageWeightGrams = 0` → `400`.
  - [ ] `GET /api/pond-registers?pondId=1&from=2024-06-01&to=2024-05-01` → `400`.
  - [ ] Apagar `msvc-ponds` y hacer `POST` → `503` con mensaje amigable.
  - [ ] Hacer cualquier request sin token JWT → `401`.

- [ ] **Verificar Eureka:** microservicio aparece registrado como `MSVC-POND-REGISTERS` en `:8761`.
- [ ] **Verificar tabla:** tabla `pond_registers` creada automáticamente en PostgreSQL.

## Documentación y cierre

- [ ] Actualizar `README.md` del microservicio con puerto, base de datos y dependencias de arranque.
- [ ] Documentar el mapeo `PondType (msvc-ponds) → ProductionStage (msvc-pond-registers)` en un comentario en `PondsClient.java`.
- [ ] Validar contra todos los criterios de aceptación de `spec.md`.
- [ ] Mover la feature a "Hecho" en `../../constitution/roadmap.md`.

## Mantenimiento (checklist recurrente)

- [ ] Si `msvc-ponds` cambia los valores del enum `PondType`, actualizar el mapeo en `PondsClient.java` y re-ejecutar `PondsClientTest`.
- [ ] Si `msvc-ponds` cambia el contrato de `GET /api/ponds/{id}`, actualizar `client/dto/PondResponseDto.java`.
- [ ] Si la fórmula de biomasa cambia (ej. usar factor de conversión por especie), actualizar `PondRegisterServiceImpl.updateWeight` y los tests correspondientes.
- [ ] Cuando `msvc-supplies` esté disponible, añadir `SuppliesClient` y el descuento de inventario en `createDailyRegister`, sin modificar la lógica existente.
