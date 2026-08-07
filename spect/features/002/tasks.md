# msvc-ponds · Gestión de Estanques Piscícolas — Tareas

_Checklist accionable derivada del `plan.md`. Marca `[x]` al completar cada tarea._

## Configuración inicial

- [ ] Crear la base de datos `fishcontrol_ponds` en PostgreSQL.
- [ ] Reemplazar el contenido de `pom.xml` con las dependencias definidas en `plan.md` §1.
- [ ] Reemplazar el contenido de `application.properties` con la configuración definida en `plan.md` §1.
- [ ] Añadir `@EnableDiscoveryClient` a `MsvcpondsApplication.java`.

## Seguridad

- [ ] Implementar `config/SecurityConfig.java` con validación de JWT (issuer + audience Auth0).

## Modelo de dominio

- [ ] Implementar `entity/PoundType.java` con valores `ALEVINAJE`, `DEDINAGE`, `ENGORDE`.
- [ ] Implementar `entity/pondstatus.java` con valores `AVAILABLE`, `OCCUPIED`.
- [ ] Implementar `entity/Pound.java` con todos los campos y el hook `@PrePersist`.

## Acceso a datos

- [ ] Implementar `repository/PoundRepository.java` con los 6 métodos de consulta derivados.

## DTOs

- [ ] Implementar `dto/PoundRequestDto.java`.
- [ ] Implementar `dto/PoundResponseDto.java`.
- [ ] Crear `dto/AssignBatchDto.java` _(archivo nuevo, no estaba en el esqueleto)_.
- [ ] Implementar `dto/TransferRequestDto.java`.
- [ ] Crear `dto/MortalityReportDto.java` _(archivo nuevo, no estaba en el esqueleto)_.

## Mapper

- [ ] Implementar `mapper/PoundMapper.java` con `toEntity` y `toResponseDto`.

## Cliente HTTP hacia msvc-batches

- [ ] Crear `config/BatchesClientConfig.java` con el `@Bean` de `RestClient` _(archivo nuevo)_.
- [ ] Crear `client/BatchesClient.java` con los métodos `existsBatch` y `applyMortality` _(archivo nuevo)_.
- [ ] Verificar que ambos métodos propagan el JWT desde el `SecurityContextHolder`.
- [ ] Verificar que los errores de red se capturan y se relanza excepción que resulta en `503`.

## Capa de servicio

- [ ] Declarar la interfaz `service/pondservice.java` con los 8 métodos.
- [ ] Implementar `service/impl/pondserviceImpl.java`.
  - [ ] `createPound` — persistir estanque con estado inicial.
  - [ ] `getAllponds` — consulta de solo lectura.
  - [ ] `getPoundById` — lanza `PoundNotFoundException` si no existe.
  - [ ] `getpondsByBatch` — filtrar por `batchId`.
  - [ ] `assignBatchToPound` — aplicar RN-01 (estanque libre) y RN-02 (lote existe en msvc-batches).
  - [ ] `transferAnimals` — aplicar RN-04 completa (validar origen, destino, actualizar ambos, registrar historial).
  - [ ] `reportMortality` — aplicar RN-05 (llamar a `BatchesClient.applyMortality` antes de persistir).
  - [ ] `deletePound` — aplicar RN-06 (solo estanques `AVAILABLE`).

## Manejo de excepciones

- [ ] Implementar `exception/PoundNotFoundException.java`.
- [ ] Implementar `exception/PoundOccupiedException.java`.
- [ ] Implementar `exception/InvalidTransferException.java`.
- [ ] Implementar `exception/ErrorResponse.java`.
- [ ] Implementar `exception/GlobalExceptionHandler.java` con los 5 handlers requeridos.

## Controlador

- [ ] Implementar `controller/PoundController.java` con los 8 endpoints.

## Pruebas y validación

- [ ] Arrancar el microservicio y verificar que aparece en Eureka (`:8761`).
- [ ] Verificar que la tabla `ponds` se crea automáticamente en PostgreSQL.
- [ ] Probar en Postman el flujo completo:
  - [ ] `POST /api/ponds` — crear estanque.
  - [ ] `POST /api/ponds/{id}/assign` — asignar lote (con `msvc-batches` corriendo).
  - [ ] `GET /api/ponds/batch/{batchId}` — listar estanques del lote.
  - [ ] `POST /api/ponds/{id}/transfer` — trasladar animales entre estanques.
  - [ ] `POST /api/ponds/{id}/mortality` — reportar muertes y verificar que `msvc-batches` actualiza `currentAnimalCount`.
  - [ ] `DELETE /api/ponds/{id}` — intentar eliminar estanque ocupado (debe dar `409`).
  - [ ] `DELETE /api/ponds/{id}` — eliminar estanque vacío (debe dar `204`).
- [ ] Verificar que sin token JWT todos los endpoints devuelven `401`.
- [ ] Verificar que con `msvc-batches` apagado, el endpoint de mortalidad devuelve `503` (no `500`).
- [ ] Validar contra todos los criterios de aceptación de `spec.md`.

## Documentación

- [ ] Actualizar el `README.md` del microservicio con el puerto, base de datos y dependencias de arranque.

## Mantenimiento (checklist recurrente)

_Pasos a repetir si en el futuro se modifica la integración con `msvc-batches`._

- [ ] Revisar que `BatchesClient` sigue siendo compatible con el contrato de `msvc-batches` (`GET /api/batches/{id}` y `PATCH /api/batches/{id}/mortality`).
- [ ] Verificar que el payload `{ "deadCount": N }` sigue siendo el body esperado por `msvc-batches`.
- [ ] Re-ejecutar el flujo de mortalidad en Postman para confirmar la sincronización entre ambos servicios.
