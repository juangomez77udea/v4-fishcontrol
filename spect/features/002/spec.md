# msvc-ponds · Gestión de Estanques Piscícolas

**Estado:** propuesta

## Qué hace

Permite registrar y administrar los estanques de una granja acuícola. El administrador puede crear estanques clasificados por etapa productiva (Alevinaje, Dedinage, Engorde), asignar lotes de peces a ellos, trasladar animales entre estanques y reportar eventos de mortalidad. Cada estanque refleja en tiempo real la cantidad de animales que aloja y su estado de ocupación.

## Por qué

El sistema FishControl necesita trazabilidad absoluta del ciclo de vida de cada lote: saber en qué estanques estuvo, cuántos animales había en cada uno y cuándo se movieron. Sin este microservicio no es posible registrar la distribución física del lote ni conectar los eventos de mortalidad locales (por estanque) con el conteo global del lote en `msvc-batches`. Es el eslabón que une la producción física con los datos del lote.

## Criterios de aceptación

- [ ] Se puede crear un estanque indicando únicamente su tipo (`ALEVINAJE`, `DEDINAGE`, `ENGORDE`). El estanque nace con `status = AVAILABLE` y `animalCount = 0`.
- [ ] Se puede asignar un lote a un estanque disponible, indicando `batchId`, `animalCount` y `entryDate`. El sistema valida con `msvc-batches` que el lote exista antes de asignar.
- [ ] Un estanque `OCCUPIED` rechaza una nueva asignación de lote con `409 Conflict`.
- [ ] Un mismo lote puede distribuirse en múltiples estanques simultáneamente.
- [ ] Se pueden trasladar animales de un estanque a otro. El `animalCount` del origen disminuye y el del destino aumenta. Si el origen queda en `0`, pasa a `AVAILABLE`.
- [ ] No se puede trasladar animales a un estanque ocupado por un lote diferente (`409 Conflict`).
- [ ] Se puede reportar mortalidad en un estanque. El `animalCount` local disminuye y se notifica automáticamente a `msvc-batches` para actualizar el `currentAnimalCount` del lote.
- [ ] Si `animalCount` de un estanque llega a `0` por mortalidad, el estanque pasa a `AVAILABLE` automáticamente.
- [ ] Los campos `transferDate` y `transferTargetPoundId` quedan registrados como historial del último traslado y no se borran al vaciar el estanque.
- [ ] Se puede consultar la lista de estanques que alojan un lote concreto (`GET /api/pounds/batch/{batchId}`).
- [ ] Solo se puede eliminar un estanque con `status = AVAILABLE`.
- [ ] Todos los endpoints requieren JWT válido contra el issuer de Auth0. Sin token o con token inválido se responde `401 Unauthorized`.
- [ ] Todos los errores devuelven una respuesta estandarizada con `status`, `error`, `message`, `timestamp` y `path`.
- [ ] El microservicio se registra en Eureka como `msvc-pounds` en el puerto `8008`.

## Fuera de alcance

- Historial completo de traslados (log de movimientos): solo se persiste el **último** traslado por estanque. Un historial detallado se diferirá a una feature de trazabilidad avanzada.
- Notificación a `msvc-batches` sobre traslados (solo se notifica mortalidad).
- Gestión de la capacidad máxima de cada estanque: no se valida límite de animales por estanque en esta versión.
- Creación o modificación de lotes: eso corresponde exclusivamente a `msvc-batches`.
- Autenticación entre microservicios mediante service accounts dedicados: en esta versión se propaga el JWT del usuario final.
