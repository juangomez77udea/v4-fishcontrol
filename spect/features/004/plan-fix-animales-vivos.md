# Plan de corrección · Feature 004 — Animales vivos no se actualizan tras registrar mortalidad

> **Tipo:** Bug fix — sincronización de estado entre microservicios
> **Severidad:** Alta — dato crítico de producción incorrecto
> **Microservicios afectados:** `pond_register` · `msvc-ponds` · `msvc-batches`
> **Estado:** Implementado ✅ (Jul 2026)

---

## 1. Diagnóstico (completado)

### Estado actual del código

#### ✅ `msvc-batches` — YA FUNCIONA

| Aspecto | Estado |
|---|---|
| Entidad `Batch` con campo `currentAnimalCount` (`current_animal_count`) | ✅ |
| Endpoint `PATCH /api/batches/{id}/mortality` | ✅ `BatchController.java:59` |
| DTO `MortalityUpdateDto{deadCount}` con `@Min(1)` | ✅ |
| Service `applyMortality(id, deadCount)` con `@Transactional` | ✅ `BatchServiceImpl.java:95` |
| Validación `remaining >= 0` | ✅ `BatchServiceImpl.java:100` |
| Pruebas unitarias (`BatchServiceMortalityTest`) | ✅ (7 casos) |

#### ✅ `msvc-ponds` — YA FUNCIONA

| Aspecto | Estado |
|---|---|
| Entidad `Pond` con campo `animalCount` (`animal_count`) | ✅ |
| Endpoint `POST /api/ponds/{id}/mortality` | ✅ `PondController.java:54` |
| DTO `MortalityReportDto{deadCount}` con `@Min(1)` | ✅ |
| Service `reportMortality(pondId, dto)` con `@Transactional` | ✅ `PondServiceImpl.java:148` |
| Validación pond OCCUPIED y `deadCount <= animalCount` | ✅ `PondServiceImpl.java:151-160` |
| **Propagación a msvc-batches** via `batchesClient.applyMortality()` | ✅ `PondServiceImpl.java:162` |
| Si `animalCount == 0`: limpia batchId y setea AVAILABLE | ✅ `PondServiceImpl.java:166-170` |

#### ❌ `pond_register` — EL BUG

| Aspecto | Estado |
|---|---|
| Endpoint `POST /api/pond-registers` | ✅ |
| Consulta `PondsClient.getPond(pondId)` (obtiene `batchId`, `animalCount`) | ✅ |
| Guarda el registro en BD | ✅ |
| **Propagación de mortalidad a msvc-ponds o msvc-batches** | **❌ NO EXISTE** |

### Causa raíz

`PondRegisterServiceImpl.createDailyRegister()` guarda la mortalidad en la tabla `pond_registers`, pero **nunca llama** al endpoint `POST /api/ponds/{id}/mortality` de `msvc-ponds`. Como resultado:

- `pond_register` tiene el dato histórico de mortalidad  ✅
- `msvc-ponds.animalCount` **nunca se descuenta** ❌
- `msvc-batches.currentAnimalCount` **nunca se descuenta** ❌

### Flujo de comunicación existente

```
pond_register (POST /api/pond-registers)
  │
  ├── GET  /api/ponds/{id}  ─────────────────► msvc-ponds  (consulta, sí existe)
  │
  └── (falta) POST /api/ponds/{id}/mortality ──► msvc-ponds
                                                   │
                                                   └── PATCH /api/batches/{id}/mortality ──► msvc-batches
```

---

## 2. Solución

### Estrategia

Aprovechar la cadena de propagación **existente**:

```
pond_register  ──call──►  msvc-ponds  ──call──►  msvc-batches
   (nuevo)           POST /{id}/mortality    PATCH /{id}/mortality
```

**Por qué esta opción:**
- `msvc-ponds` ya sabe el `batchId` del estanque (lo tiene en su entidad)
- `msvc-ponds` ya propaga a `msvc-batches` (en `reportMortality()`)
- `pond_register` solo necesita un cliente HTTP hacia `msvc-ponds` (ya lo tiene, solo hay que agregar un método)
- No se necesita tocar ni `msvc-ponds` ni `msvc-batches` en este fix

### Mecanismo de tolerancia a fallos (consistencia eventual)

- Si la llamada a `POST /api/ponds/{id}/mortality` **falla** (servicio caído, error de red, etc.):
  - Se **loggea el error** con `log.error()`
  - El registro diario **se guarda igual** (no se revierte)
  - El valor de animales vivos queda desactualizado hasta que se reintente
  - Esto es aceptable porque el registro histórico de mortalidad no se pierde

- Justificación: el endpoint de mortalidad incluye validaciones (estanque ocupado, no exceder animales vivos). Si la validación falla, `msvc-ponds` responderá con 4xx y la excepción se propaga hacia arriba, revirtiendo el registro. Esto preserva la consistencia en el caso crítico.

### Vista previa del flujo corregido

```
POST /api/pond-registers (pond_register)  body: { pondId, date, mortality, foodSuppliedGrams }
  │
  ├── 1. PondsClient.getPond(pondId) ── GET /api/ponds/{id}
  │      → Valida que pond exista y esté OCCUPIED
  │
  ├── 2. mapper.toEntity(dto, stage)
  │
  ├── 3. repository.save(entity)
  │
  ├── 4. PondsClient.reportMortality(pondId, mortality) ── POST /api/ponds/{id}/mortality (NUEVO)
  │      → body: { deadCount: mortality }
  │      → msvc-ponds valida y descuenta animalCount
  │      → msvc-ponds propaga a msvc-batches (PATCH /api/batches/{id}/mortality)
  │
  └── 5. Retorna PondRegisterResponseDto
```

---

## 3. Cambios requeridos

### 3.1 `pond_register` — `PondsClient.java`

Agregar método para reportar mortalidad:

```java
public void reportMortality(Long pondId, Integer deadCount) {
    try {
        pondsRestClient.post()
                .uri("/api/ponds/{id}/mortality", pondId)
                .header("Authorization", "Bearer " + getToken())
                .body(Map.of("deadCount", deadCount))
                .retrieve()
                .toBodilessEntity();
        log.info("Mortalidad notificada a msvc-ponds para estanque ID={}: -{}", pondId, deadCount);
    } catch (HttpClientErrorException e) {
        if (e.getStatusCode() == HttpStatus.UNPROCESSABLE_ENTITY) {
            throw new InvalidMortalityException(
                    "La mortalidad registrada supera los animales vivos en el estanque");
        }
        if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
            throw new PondNotFoundException("El estanque con ID " + pondId + " no existe");
        }
        log.error("Error HTTP al notificar mortalidad a msvc-ponds: {}", e.getMessage());
        throw new PondsServiceUnavailableException("No se pudo comunicar con el servicio de estanques");
    } catch (Exception e) {
        log.error("Error al notificar mortalidad a msvc-ponds: {}", e.getMessage());
        throw new PondsServiceUnavailableException("No se pudo comunicar con el servicio de estanques");
    }
}
```

### 3.2 `pond_register` — Crear `InvalidMortalityException.java`

Nueva excepción para cuando la mortalidad supera los animales vivos en el estanque:

```java
package com.jcgj.fishControl.msvc_pond_register.exception;

public class InvalidMortalityException extends RuntimeException {
    public InvalidMortalityException(String message) {
        super(message);
    }
}
```

### 3.3 `pond_register` — Registrar en `GlobalExceptionHandler.java`

Agregar manejo HTTP para `InvalidMortalityException` → `422 Unprocessable Entity`:

```java
@ExceptionHandler(InvalidMortalityException.class)
public ResponseEntity<ErrorResponse> handleInvalidMortality(InvalidMortalityException e) {
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
            .body(new ErrorResponse(e.getMessage()));
}
```

### 3.4 `pond_register` — `PondRegisterServiceImpl.java`

Modificar `createDailyRegister()` para llamar a `pondsClient.reportMortality()` después de guardar el registro:

```java
@Override
@Transactional
public PondRegisterResponseDto createDailyRegister(PondRegisterRequestDto dto) {
    PondResponseDto pond = pondsClient.getPond(dto.getPondId());

    if ("AVAILABLE".equals(pond.getStatus())) {
        throw new PondEmptyException("El estanque no tiene un lote activo asignado");
    }

    ProductionStage stage = mapPondTypeToStage(pond.getPondType());
    PondRegister entity = mapper.toEntity(dto, stage);
    entity = repository.save(entity);

    try {
        pondsClient.reportMortality(dto.getPondId(), dto.getMortality());
    } catch (PondsServiceUnavailableException e) {
        log.error("No se pudo actualizar animales vivos en estanque ID={} tras registrar mortalidad. {}",
                dto.getPondId(), e.getMessage());
    }

    log.info("Registro diario creado ID={} para estanque ID={}, mortalidad={}",
            entity.getId(), entity.getPondId(), dto.getMortality());
    return mapper.toResponseDto(entity);
}
```

**Nota:** Solo se captura `PondsServiceUnavailableException` (servicio caído o error de red). 
`InvalidMortalityException` y `PondNotFoundException` (errores 4xx del cliente) **no se capturan** — 
se propagan para que el `@Transactional` revierta el registro, preservando la consistencia.

### 3.5 `pond_register` — Actualizar tests `PondRegisterServiceImplTest.java`

Agregar verificación de que `pondsClient.reportMortality()` es llamado con los argumentos correctos en el test `createDailyRegister_success`:

```java
verify(pondsClient).reportMortality(1L, 3);
```

Agregar nuevos casos de prueba:
- `createDailyRegister_mortalityPropagationFails_registerStillSaved`: cuando la propagación falla, el registro se guarda igual
- `createDailyRegister_mortalityExceedsAnimals_throwsException`: cuando msvc-ponds rechaza la mortalidad

---

## 4. Archivos a modificar (resumen)

| # | Archivo | Acción | Microservicio |
|---|---|---|---|
| 1 | `client/PondsClient.java` | Agregar método `reportMortality()` | `pond_register` |
| 2 | `exception/InvalidMortalityException.java` | **CREAR** nueva excepción | `pond_register` |
| 3 | `exception/GlobalExceptionHandler.java` | Agregar handler para 422 | `pond_register` |
| 4 | `service/impl/PondRegisterServiceImpl.java` | Llamar `pondsClient.reportMortality()` | `pond_register` |
| 5 | `service/impl/PondRegisterServiceImplTest.java` | Actualizar tests existentes + agregar nuevos | `pond_register` (tests) |

**No se requieren cambios en:**
- `msvc-ponds` — el endpoint `POST /api/ponds/{id}/mortality` ya existe y funciona
- `msvc-batches` — el endpoint `PATCH /api/batches/{id}/mortality` ya existe y funciona
- `msvc-ponds` → `BatchesClient` — la propagación a batches ya está implementada

---

## 5. Orden de implementación (completado ✅)

1. ✅ Crear `InvalidMortalityException.java`
2. ✅ Agregar handler en `GlobalExceptionHandler.java`
3. ✅ Agregar `reportMortality()` en `PondsClient.java`
4. ✅ Modificar `createDailyRegister()` en `PondRegisterServiceImpl.java`
5. ✅ Actualizar tests unitarios (2 nuevos casos)
6. ✅ Verificar compilación y tests (todos pasan)

---

## 6. Verificación

- [x] Compila cada microservicio sin errores
- [x] `cd pond_register && mvn test` — todos los tests pasan (33 tests)
- [x] `cd msvc-batches && mvn test` — todos los tests pasan (39 tests)
- [x] `cd msvc-ponds && mvn test` — todos los tests pasan (1 test)
- [ ] `POST /api/pond-registers` con mortalidad → `GET /api/ponds/{id}` muestra `animalCount` reducido (verificar en entorno real)
- [ ] `POST /api/pond-registers` con mortalidad → `GET /api/batches/{id}` muestra `currentAnimalCount` reducido (verificar en entorno real)
- [ ] Mortalidad > animales vivos → responde `422 Unprocessable Entity`
- [ ] Si `msvc-ponds` no está disponible → el registro se guarda igual, se loggea el error

---

## 7. Script de corrección histórica

Si hay registros de mortalidad previos cuyo descuento nunca se aplicó, ejecutar un script SQL/endpoint una sola vez que:

1. Por cada `pondId`, sumar todas las `mortality` de `pond_registers`
2. `UPDATE ponds SET animal_count = animal_count - suma_mortalidad WHERE id = pondId`
3. Propagar a batches: por cada batchId afectado, sumar mortalidad de sus ponds y descontar

Esto queda fuera del scope de esta implementación pero debe planificarse.
