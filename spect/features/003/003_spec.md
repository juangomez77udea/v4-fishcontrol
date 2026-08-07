# 003 · Registros Diarios de Estanques (`msvc-pond-registers`)

**Estado:** propuesta

## Qué hace

Permite a técnicos y administradores de la granja registrar diariamente las métricas operativas de cada estanque: mortalidad de animales, alimento suministrado y, de forma periódica (~15 días), el peso promedio del lote. A partir de estos datos el sistema calcula automáticamente la **biomasa total** del estanque y mantiene un historial trazable del rendimiento productivo a lo largo del ciclo de vida de cada lote.

Cada registro queda vinculado al estanque, a la etapa productiva vigente en ese momento (`ALEVINAJE`, `LEVANTE`, `ENGORDE`) y a la fecha exacta, formando una línea de tiempo auditable que no se altera aunque el lote sea trasladado a otro estanque en el futuro.

## Por qué

Sin este microservicio el sistema no puede responder las preguntas operativas más críticas de la granja: ¿cuántos animales vivos hay hoy en este estanque?, ¿cuánto pesa la biomasa disponible para cosecha?, ¿cuánto alimento se ha consumido esta semana? `msvc-batches` y `msvc-ponds` gestionan el ciclo de vida macro del lote (ingreso, traslado, faenado) pero no tienen granularidad diaria. Este microservicio genera los datos de operación diaria que alimentan dashboards, reportes de conversión alimenticia y proyecciones de cosecha.

## Historias de Usuario

---

### HU-01 · Registro Diario de Métricas del Estanque

**Como** técnico de la granja,
**quiero** registrar los datos diarios de mortalidad y alimento suministrado en un estanque,
**para** mantener el control sanitario y alimentario de la producción.

**Endpoint:** `POST /api/pond-registers`

**Payload de ejemplo:**
```json
{
  "pondId": 2,
  "date": "2024-05-14",
  "mortality": 3,
  "foodSuppliedGrams": 1500.0
}
```

**Respuesta esperada `201 Created`:**
```json
{
  "id": 1,
  "pondId": 2,
  "stage": "ALEVINAJE",
  "date": "2024-05-14",
  "mortality": 3,
  "foodSuppliedGrams": 1500.0,
  "averageWeightGrams": null,
  "calculatedBiomassKg": null
}
```

#### Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-01-1 | El sistema crea el registro y devuelve `201 Created` con el objeto completo incluyendo `id` generado y `stage` precargado desde `msvc-ponds`. |
| CA-01-2 | El campo `stage` se precarga automáticamente consultando la etapa productiva vigente del estanque en `msvc-ponds`. |
| CA-01-3 | El campo `mortality` acepta `0` (día sin muertes) o entero positivo. |
| CA-01-4 | El campo `foodSuppliedGrams` acepta `0.0` (día sin alimentación) o decimal positivo. |
| CA-01-5 | `averageWeightGrams` y `calculatedBiomassKg` quedan en `null` al crear el registro diario base. |
| CA-01-6 | El registro queda persistido en la base de datos `fishcontrol_pond_registers`. |

#### Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-01-1 | `date` es una fecha futura. | `400 Bad Request` — "La fecha del registro no puede ser futura" |
| CR-01-2 | `mortality` es negativo. | `400 Bad Request` — "La mortalidad no puede ser negativa" |
| CR-01-3 | `foodSuppliedGrams` es negativo. | `400 Bad Request` — "Los gramos de alimento no pueden ser negativos" |
| CR-01-4 | `pondId` es nulo o ausente. | `400 Bad Request` — "El ID del estanque es obligatorio" |
| CR-01-5 | El estanque no tiene lote asignado (`status = AVAILABLE` en `msvc-ponds`). | `422 Unprocessable Entity` — "El estanque no tiene un lote activo asignado" |
| CR-01-6 | El estanque no existe en `msvc-ponds`. | `404 Not Found` — "El estanque con ID X no existe" |
| CR-01-7 | `msvc-ponds` no responde. | `503 Service Unavailable` — "No se pudo comunicar con el servicio de estanques" |
| CR-01-8 | Token JWT ausente o inválido. | `401 Unauthorized` |

---

### HU-02 · Registro Periódico de Pesaje y Cálculo de Biomasa

**Como** biólogo o administrador de la granja,
**quiero** registrar el peso promedio de los animales de un estanque cada ~15 días,
**para** que el sistema calcule automáticamente la biomasa total y pueda monitorear el desarrollo físico del lote.

**Endpoint:** `PATCH /api/pond-registers/{id}/weight`

**Payload de ejemplo:**
```json
{
  "averageWeightGrams": 85.5
}
```

**Fórmula:**
```
Animales Actuales   = animalCount del estanque (desde msvc-ponds, ya descuenta mortalidades)
Biomasa Total (g)   = Animales Actuales × Peso Promedio (g)
Biomasa Total (kg)  = Biomasa Total (g) / 1000
```

**Respuesta esperada `200 OK`:**
```json
{
  "id": 1,
  "pondId": 2,
  "stage": "ALEVINAJE",
  "date": "2024-05-14",
  "mortality": 3,
  "foodSuppliedGrams": 1500.0,
  "averageWeightGrams": 85.5,
  "calculatedBiomassKg": 36.2175
}
```

#### Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-02-1 | El sistema actualiza el registro con `averageWeightGrams` y persiste `calculatedBiomassKg` calculado. |
| CA-02-2 | El `animalCount` se consulta en tiempo real desde `msvc-ponds` en el momento del cálculo. |
| CA-02-3 | El resultado `calculatedBiomassKg` se devuelve en la respuesta con precisión decimal. |
| CA-02-4 | Se puede actualizar el peso de un registro existente (recalcula la biomasa). |

#### Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-02-1 | `averageWeightGrams` es ≤ 0. | `400 Bad Request` — "El peso promedio debe ser mayor a cero" |
| CR-02-2 | `animalCount` del estanque es `0`. | `422 Unprocessable Entity` — "No se puede calcular la biomasa: el estanque no tiene animales activos" |
| CR-02-3 | El registro con el `id` dado no existe. | `404 Not Found` — "Registro no encontrado con ID: X" |
| CR-02-4 | `msvc-ponds` no responde al consultar `animalCount`. | `503 Service Unavailable` — "No se pudo consultar el número de animales actuales" |
| CR-02-5 | Token JWT ausente o inválido. | `401 Unauthorized` |

---

### HU-03 · Consultar Historial de Registros por Estanque

**Como** administrador de la granja,
**quiero** consultar todos los registros históricos de un estanque en un rango de fechas,
**para** analizar la evolución de mortalidad, consumo de alimento y biomasa a lo largo del tiempo.

**Endpoint:** `GET /api/pond-registers?pondId={id}&from={fecha}&to={fecha}`

#### Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-03-1 | Devuelve `200 OK` con lista de registros del estanque en el rango indicado (ambas fechas inclusive). |
| CA-03-2 | Si no se especifica rango, devuelve todos los registros del estanque sin filtro de fecha. |
| CA-03-3 | Si no hay registros en el rango, devuelve `200 OK` con `[]`. |
| CA-03-4 | Los registros se devuelven ordenados por `date` ascendente. |
| CA-03-5 | Cada registro incluye todos los campos del `PondRegisterResponseDto`. |

#### Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-03-1 | `from` es posterior a `to`. | `400 Bad Request` — "La fecha de inicio no puede ser posterior a la fecha de fin" |
| CR-03-2 | `pondId` no se proporciona. | `400 Bad Request` — "El parámetro pondId es obligatorio" |
| CR-03-3 | Token JWT ausente o inválido. | `401 Unauthorized` |

---

### HU-04 · Consultar un Registro por ID

**Como** técnico o administrador,
**quiero** consultar el detalle de un registro específico por su ID,
**para** verificar los datos ingresados y la biomasa calculada.

**Endpoint:** `GET /api/pond-registers/{id}`

#### Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-04-1 | Devuelve `200 OK` con el objeto completo del registro. |
| CA-04-2 | Los campos `averageWeightGrams` y `calculatedBiomassKg` son `null` si no se registró peso ese día. |

#### Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-04-1 | El ID no existe. | `404 Not Found` — "Registro no encontrado con ID: X" |
| CR-04-2 | Token JWT ausente o inválido. | `401 Unauthorized` |

---

### HU-05 · Eliminar un Registro

**Como** administrador,
**quiero** poder eliminar un registro incorrecto,
**para** corregir datos ingresados por error.

**Endpoint:** `DELETE /api/pond-registers/{id}`

#### Criterios de Aceptación

| # | Criterio |
|---|---|
| CA-05-1 | Devuelve `204 No Content` al eliminar exitosamente. |
| CA-05-2 | El registro no es accesible tras la eliminación (`GET /{id}` → `404`). |

#### Criterios de Rechazo

| # | Escenario | Respuesta esperada |
|---|---|---|
| CR-05-1 | El ID no existe. | `404 Not Found` — "Registro no encontrado con ID: X" |
| CR-05-2 | Token JWT ausente o inválido. | `401 Unauthorized` |

---

## Criterios de aceptación globales de la feature

- [ ] El registro diario captura `mortality`, `foodSuppliedGrams`, `stage` (precargado de `msvc-ponds`) y `date`.
- [ ] El pesaje periódico calcula `calculatedBiomassKg` usando el `animalCount` en tiempo real de `msvc-ponds`.
- [ ] El historial es consultable por `pondId` con filtro opcional de rango de fechas.
- [ ] Los errores de comunicación con `msvc-ponds` resultan en `503`, nunca en `500`.
- [ ] Todos los endpoints requieren JWT válido contra Auth0.
- [ ] Todos los errores devuelven `ErrorResponse` estandarizado con `status`, `error`, `message`, `timestamp` y `path`.
- [ ] El microservicio se registra en Eureka como `msvc-pond-registers` en el puerto `8009`.

## Fuera de alcance

- Integración con `msvc-supplies` para descontar alimento del inventario: se difiere a cuando `msvc-supplies` esté construido.
- Cálculo de Tasa de Conversión Alimenticia (TCA): se difiere al módulo de reportes/indicadores.
- Notificaciones automáticas por umbrales de mortalidad alta: se difieren a una feature de alertas.
- Sincronización por eventos (Kafka/RabbitMQ): en esta versión la integración es síncrona REST; la mensajería asíncrona se evaluará en una fase de escalabilidad.
- Endpoints de resumen/agregados por lote o período: se difieren al módulo de reportes.
