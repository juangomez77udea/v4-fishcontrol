# Plan de Desarrollo — `msvc-supplies`
> Microservicio CRUD para insumos de producción piscícola  
> Stack: Spring Boot 3.5.14 · Java 17 · PostgreSQL · Spring Security + OAuth2 Resource Server · Eureka Client  
> Autenticación delegada a `msvc-user` mediante tokens JWT

---

## Contexto general

`msvc-supplies` expone una API REST para gestionar los insumos utilizados en una granja productora de peces (alimentos, medicamentos, químicos, equipos, etc.). Todos los endpoints requieren un token JWT válido emitido por `msvc-user`. El microservicio se registra en el servidor Eureka del proyecto `FishControl`.

---

## Épicas

| ID | Épica |
|----|-------|
| E1 | Configuración base del microservicio |
| E2 | Seguridad y control de acceso |
| E3 | Gestión de categorías de insumos |
| E4 | Gestión de insumos (CRUD principal) |
| E5 | Consultas y filtros |
| E6 | Manejo de errores y validaciones globales |
| E7 | Pruebas |

---

## E1 · Configuración base del microservicio

### HU-01 · Estructura inicial del proyecto

**Como** desarrollador  
**Quiero** tener la estructura base del microservicio configurada  
**Para** poder comenzar a desarrollar funcionalidades sobre una base estable

**Criterios de aceptación:**
- El proyecto compila sin errores con `mvn clean install`.
- El módulo `msvc-supplies` está registrado en el `pom.xml` raíz.
- La clase principal `MsvcSuppliesApplication` existe y arranca sin errores.
- El archivo `application.properties` contiene las propiedades mínimas: `spring.application.name`, puerto, datasource y configuración Eureka.
- La conexión a PostgreSQL se establece correctamente al arrancar.
- La aplicación se registra en el servidor Eureka y aparece como `UP`.

**Criterios de rechazo:**
- El proyecto no compila o lanza excepciones en el arranque.
- La aplicación no aparece en el dashboard de Eureka.
- Las credenciales de base de datos están hardcodeadas en el código fuente (deben ir en `application.properties` o variables de entorno).

---

### HU-02 · Configuración de la base de datos

**Como** desarrollador  
**Quiero** que Hibernate gestione el esquema de la base de datos automáticamente en desarrollo  
**Para** no tener que crear las tablas manualmente durante el desarrollo

**Criterios de aceptación:**
- `spring.jpa.hibernate.ddl-auto` está configurado en `update` para el perfil de desarrollo.
- Las tablas se crean automáticamente al arrancar la aplicación por primera vez.
- El esquema incluye al menos las tablas `supply_categories` y `supplies`.
- Se puede conectar a la base de datos desde un cliente externo (DBeaver, pgAdmin, etc.).

**Criterios de rechazo:**
- La propiedad `ddl-auto` está en `create-drop` en un perfil que no sea exclusivamente de pruebas.
- La aplicación lanza `DataSourceLookupFailureException` o similar al arrancar.

---

## E2 · Seguridad y control de acceso

### HU-03 · Protección de endpoints con JWT

**Como** administrador del sistema  
**Quiero** que todos los endpoints de `msvc-supplies` requieran un token JWT válido  
**Para** que solo usuarios autenticados en `msvc-user` puedan acceder a los insumos

**Criterios de aceptación:**
- Una petición sin token recibe respuesta `401 Unauthorized`.
- Una petición con token inválido o expirado recibe respuesta `401 Unauthorized`.
- Una petición con token válido emitido por `msvc-user` recibe respuesta `200 OK` (o el código correspondiente).
- La configuración del `issuer-uri` o `jwk-set-uri` apunta al servidor de `msvc-user`.
- No existe ningún endpoint público (sin autenticación) excepto los de salud (`/actuator/health`).

**Criterios de rechazo:**
- Algún endpoint CRUD responde `200 OK` sin token.
- Tokens de fuentes externas no relacionadas con `msvc-user` son aceptados.
- La configuración de seguridad permite acceso a todos (`permitAll`) en rutas de negocio.

---

### HU-04 · Configuración de la clase `SecurityConfig`

**Como** desarrollador  
**Quiero** una clase de configuración de seguridad centralizada  
**Para** tener control claro y mantenible sobre las reglas de acceso

**Criterios de aceptación:**
- Existe una clase `SecurityConfig` anotada con `@Configuration` y `@EnableWebSecurity`.
- Se define un `SecurityFilterChain` que deniega acceso a todas las rutas por defecto, excepto `/actuator/health`.
- Se configura `oauth2ResourceServer` con JWT.
- CSRF está deshabilitado (apropiado para APIs REST stateless).
- La política de sesión es `STATELESS`.

**Criterios de rechazo:**
- La clase no existe o la seguridad usa configuración por defecto de Spring (formulario de login).
- La política de sesión no es `STATELESS`.
- CSRF está habilitado sin justificación en una API REST.

---

## E3 · Gestión de categorías de insumos

### HU-05 · Crear categoría de insumo

**Como** usuario autenticado  
**Quiero** poder crear una nueva categoría de insumo  
**Para** organizar los insumos de la granja por tipo (alimento, medicamento, químico, etc.)

**Criterios de aceptación:**
- `POST /api/v1/supply-categories` con body válido retorna `201 Created` con la categoría creada.
- El body de respuesta incluye: `id`, `name`, `description`, `createdAt`.
- El campo `name` es obligatorio y único; no se permiten duplicados.
- El campo `name` tiene entre 2 y 100 caracteres.

**Criterios de rechazo:**
- Se puede crear una categoría sin `name`.
- Se pueden crear dos categorías con el mismo `name`.
- La respuesta no incluye el `id` generado.
- Un request sin token recibe `201` en lugar de `401`.

---

### HU-06 · Listar categorías de insumos

**Como** usuario autenticado  
**Quiero** obtener la lista de todas las categorías de insumos  
**Para** conocer las opciones disponibles al registrar un insumo

**Criterios de aceptación:**
- `GET /api/v1/supply-categories` retorna `200 OK` con la lista de categorías.
- Si no hay categorías, retorna `200 OK` con lista vacía `[]`.
- Cada elemento incluye: `id`, `name`, `description`.

**Criterios de rechazo:**
- El endpoint retorna `404` cuando no hay datos.
- La respuesta no es un array JSON.
- Un request sin token recibe `200` en lugar de `401`.

---

### HU-07 · Actualizar categoría de insumo

**Como** usuario autenticado  
**Quiero** poder actualizar los datos de una categoría existente  
**Para** corregir o ampliar su información

**Criterios de aceptación:**
- `PUT /api/v1/supply-categories/{id}` con body válido retorna `200 OK` con la categoría actualizada.
- Si el `id` no existe, retorna `404 Not Found`.
- Se validan las mismas restricciones que en la creación.
- El campo `updatedAt` se actualiza automáticamente.

**Criterios de rechazo:**
- Se puede actualizar una categoría con `name` vacío.
- Actualizar con un `name` ya usado por otra categoría retorna `200` en vez de `409 Conflict`.
- Un `id` inexistente retorna `200` o `500` en vez de `404`.

---

### HU-08 · Eliminar categoría de insumo

**Como** usuario autenticado  
**Quiero** poder eliminar una categoría  
**Para** mantener limpio el catálogo de categorías

**Criterios de aceptación:**
- `DELETE /api/v1/supply-categories/{id}` retorna `204 No Content` si la eliminación es exitosa.
- Si el `id` no existe, retorna `404 Not Found`.
- No se puede eliminar una categoría que tenga insumos asociados; en ese caso retorna `409 Conflict` con mensaje descriptivo.

**Criterios de rechazo:**
- Se elimina una categoría que tiene insumos activos asociados.
- Un `id` inexistente retorna `204` en vez de `404`.
- La respuesta de eliminación exitosa retorna `200` con body en vez de `204`.

---

## E4 · Gestión de insumos (CRUD principal)

### HU-09 · Registrar un insumo

**Como** usuario autenticado  
**Quiero** registrar un nuevo insumo en el sistema  
**Para** llevar el control del inventario de la granja

**Criterios de aceptación:**
- `POST /api/v1/supplies` con body válido retorna `201 Created` con el insumo creado.
- El body de request incluye obligatoriamente: `name`, `categoryId`, `unit`, `stock`, `minStock`.
- El body de request incluye opcionalmente: `description`, `brand`, `price`.
- Todos los campos numéricos (`stock`, `minStock`, `price`) deben ser mayores o iguales a 0.
- El campo `unit` acepta valores del enum: `KG`, `G`, `L`, `ML`, `UNIT`.
- El campo `categoryId` debe corresponder a una categoría existente; si no existe retorna `400 Bad Request`.
- La respuesta incluye: `id`, `name`, `category` (objeto), `unit`, `stock`, `minStock`, `description`, `brand`, `price`, `createdAt`.

**Criterios de rechazo:**
- Se puede registrar un insumo sin `name`, `categoryId`, `unit`, `stock` o `minStock`.
- Se aceptan valores negativos en campos numéricos.
- Se acepta un `categoryId` que no existe en la base de datos.
- Un request sin token recibe `201` en lugar de `401`.

---

### HU-10 · Listar todos los insumos

**Como** usuario autenticado  
**Quiero** ver el listado completo de insumos  
**Para** tener visibilidad del inventario actual

**Criterios de aceptación:**
- `GET /api/v1/supplies` retorna `200 OK` con la lista de insumos.
- Si no hay insumos, retorna `200 OK` con lista vacía `[]`.
- La respuesta incluye paginación: parámetros `page` (default 0) y `size` (default 10).
- Cada elemento incluye: `id`, `name`, `category`, `unit`, `stock`, `minStock`, `brand`, `price`.

**Criterios de rechazo:**
- El endpoint retorna todos los registros sin paginación cuando hay más de 50 insumos.
- El endpoint retorna `404` cuando no hay datos.
- Un request sin token recibe `200` en lugar de `401`.

---

### HU-11 · Obtener un insumo por ID

**Como** usuario autenticado  
**Quiero** consultar el detalle completo de un insumo específico  
**Para** revisar toda su información

**Criterios de aceptación:**
- `GET /api/v1/supplies/{id}` retorna `200 OK` con el detalle completo del insumo.
- Si el `id` no existe, retorna `404 Not Found` con mensaje descriptivo.
- La respuesta incluye todos los campos del insumo incluyendo `createdAt` y `updatedAt`.

**Criterios de rechazo:**
- Un `id` inexistente retorna `200` con body vacío o `null`.
- La respuesta omite campos como `createdAt` o `updatedAt`.

---

### HU-12 · Actualizar un insumo

**Como** usuario autenticado  
**Quiero** actualizar los datos de un insumo existente  
**Para** corregir información o actualizar su descripción

**Criterios de aceptación:**
- `PUT /api/v1/supplies/{id}` con body válido retorna `200 OK` con el insumo actualizado.
- Si el `id` no existe, retorna `404 Not Found`.
- Se aplican las mismas validaciones que en la creación.
- El campo `updatedAt` se actualiza automáticamente.
- Se puede cambiar la categoría del insumo siempre que la nueva `categoryId` exista.

**Criterios de rechazo:**
- Se puede actualizar un insumo con campos obligatorios vacíos.
- Cambiar a una `categoryId` inexistente retorna `200` en vez de `400`.
- `updatedAt` no cambia tras la actualización.

---

### HU-13 · Eliminar un insumo

**Como** usuario autenticado  
**Quiero** eliminar un insumo del sistema  
**Para** depurar insumos que ya no se utilizan

**Criterios de aceptación:**
- `DELETE /api/v1/supplies/{id}` retorna `204 No Content` si la eliminación es exitosa.
- Si el `id` no existe, retorna `404 Not Found`.

**Criterios de rechazo:**
- Un `id` inexistente retorna `204` en vez de `404`.
- La respuesta de eliminación exitosa retorna `200` con body en vez de `204`.
- Un request sin token puede eliminar insumos.

---

### HU-14 · Actualizar stock de un insumo

**Como** usuario autenticado  
**Quiero** poder modificar únicamente el stock de un insumo  
**Para** registrar entradas y salidas de inventario sin modificar otros campos

**Criterios de aceptación:**
- `PATCH /api/v1/supplies/{id}/stock` con body `{ "quantity": <número>, "operation": "ADD" | "SUBTRACT" }` retorna `200 OK` con el insumo actualizado.
- `ADD` suma la cantidad al stock actual.
- `SUBTRACT` resta la cantidad; si el resultado fuera negativo retorna `400 Bad Request` con mensaje "Stock insuficiente".
- `quantity` debe ser mayor que 0.
- Si el `id` no existe, retorna `404 Not Found`.

**Criterios de rechazo:**
- Se acepta `quantity` igual a 0 o negativo.
- `SUBTRACT` permite que el stock quede en negativo.
- La operación modifica campos distintos al `stock` y `updatedAt`.

---

## E5 · Consultas y filtros

### HU-15 · Filtrar insumos por categoría

**Como** usuario autenticado  
**Quiero** filtrar el listado de insumos por categoría  
**Para** encontrar rápidamente los insumos de un tipo específico

**Criterios de aceptación:**
- `GET /api/v1/supplies?categoryId={id}` retorna solo los insumos de esa categoría.
- Si la categoría no existe, retorna `404 Not Found`.
- Si la categoría existe pero no tiene insumos, retorna `200 OK` con lista vacía.
- Soporta paginación combinada con el filtro.

**Criterios de rechazo:**
- El filtro retorna insumos de otras categorías.
- Un `categoryId` inexistente retorna `200` con lista vacía en vez de `404`.

---

### HU-16 · Consultar insumos con stock bajo

**Como** usuario autenticado  
**Quiero** obtener la lista de insumos cuyo stock actual es menor o igual al stock mínimo  
**Para** identificar qué insumos necesitan reposición

**Criterios de aceptación:**
- `GET /api/v1/supplies/low-stock` retorna `200 OK` con los insumos donde `stock <= minStock`.
- Si no hay insumos con stock bajo, retorna `200 OK` con lista vacía.
- Soporta paginación.

**Criterios de rechazo:**
- El endpoint incluye insumos cuyo `stock` es mayor que `minStock`.
- Un request sin token recibe `200` en lugar de `401`.

---

### HU-17 · Buscar insumos por nombre

**Como** usuario autenticado  
**Quiero** buscar insumos por nombre (búsqueda parcial)  
**Para** encontrar un insumo específico sin conocer su nombre completo

**Criterios de aceptación:**
- `GET /api/v1/supplies?name={texto}` retorna los insumos cuyo nombre contiene el texto buscado (case-insensitive).
- Si no hay resultados, retorna `200 OK` con lista vacía.
- Soporta paginación.

**Criterios de rechazo:**
- La búsqueda es case-sensitive.
- Un texto de búsqueda vacío retorna error en vez de la lista completa.

---

## E6 · Manejo de errores y validaciones globales

### HU-18 · Manejador global de excepciones

**Como** desarrollador  
**Quiero** un manejador global de excepciones centralizado  
**Para** que todos los errores retornen respuestas JSON consistentes y descriptivas

**Criterios de aceptación:**
- Existe una clase `GlobalExceptionHandler` anotada con `@RestControllerAdvice`.
- Todos los errores retornan un body JSON con la estructura:
  ```json
  {
    "timestamp": "...",
    "status": 400,
    "error": "Bad Request",
    "message": "Descripción del error",
    "path": "/api/v1/supplies"
  }
  ```
- `MethodArgumentNotValidException` retorna `400` con detalle de cada campo inválido.
- `EntityNotFoundException` retorna `404` con mensaje descriptivo.
- `DataIntegrityViolationException` (duplicados) retorna `409 Conflict`.
- Excepciones no controladas retornan `500` con mensaje genérico (sin exponer stacktrace).

**Criterios de rechazo:**
- Algún endpoint retorna el stacktrace de Java en la respuesta.
- Los errores de validación retornan `500` en vez de `400`.
- La estructura del body de error varía entre endpoints.

---

### HU-19 · Validaciones de entrada en DTOs

**Como** desarrollador  
**Quiero** que los DTOs de entrada tengan anotaciones de validación  
**Para** rechazar datos inválidos antes de llegar a la capa de servicio

**Criterios de aceptación:**
- Todos los DTOs de creación y actualización usan anotaciones de `jakarta.validation`.
- Los campos obligatorios usan `@NotBlank` o `@NotNull`.
- Los campos numéricos usan `@Min(0)` donde corresponda.
- Los enums usan validación personalizada o `@Pattern` para rechazar valores no permitidos.
- Los controladores usan `@Valid` en los parámetros de request body.

**Criterios de rechazo:**
- Un campo obligatorio acepta `null` o cadena vacía.
- Un campo numérico acepta valores negativos.
- Los controladores no usan `@Valid`.

---

## E7 · Pruebas

### HU-20 · Pruebas unitarias de la capa de servicio

**Como** desarrollador  
**Quiero** pruebas unitarias para los servicios del CRUD  
**Para** verificar la lógica de negocio de forma aislada

**Criterios de aceptación:**
- Existen pruebas unitarias con JUnit 5 y Mockito para `SupplyService` y `SupplyCategoryService`.
- Se cubren los escenarios: creación exitosa, actualización exitosa, eliminación exitosa, entidad no encontrada, y violación de unicidad.
- La cobertura de la capa de servicio es al menos del 80%.
- Las pruebas no requieren base de datos ni servidor levantado.

**Criterios de rechazo:**
- Las pruebas dependen de una base de datos real.
- La cobertura de servicios es menor al 80%.
- Las pruebas no verifican los casos de error (solo el happy path).

---

### HU-21 · Pruebas de integración de los controladores

**Como** desarrollador  
**Quiero** pruebas de integración para los endpoints REST  
**Para** verificar que la capa web, seguridad y servicio funcionan correctamente en conjunto

**Criterios de aceptación:**
- Existen pruebas con `@WebMvcTest` y `MockMvc` para `SupplyController` y `SupplyCategoryController`.
- Se verifican los códigos de respuesta HTTP para cada operación CRUD.
- Se verifica que peticiones sin token retornan `401`.
- Se verifica que peticiones con token inválido retornan `401`.
- Se usan mocks para la capa de servicio.

**Criterios de rechazo:**
- Las pruebas de controlador no verifican la seguridad (solo el happy path sin token).
- Las pruebas levantan el contexto completo de Spring innecesariamente para pruebas simples de controlador.

---

## Orden de implementación sugerido

```
E1 (HU-01, HU-02)
  └─► E2 (HU-03, HU-04)
        └─► E3 (HU-05, HU-06, HU-07, HU-08)
              └─► E4 (HU-09 → HU-14)
                    └─► E5 (HU-15, HU-16, HU-17)
                          └─► E6 (HU-18, HU-19)  ← puede hacerse en paralelo con E4/E5
                                └─► E7 (HU-20, HU-21)
```

---

## Estructura de paquetes sugerida

```
com.jcgj.fishControl.msvc_supplies
├── config/
│   └── SecurityConfig.java
├── controller/
│   ├── SupplyController.java
│   └── SupplyCategoryController.java
├── dto/
│   ├── request/
│   │   ├── SupplyRequestDto.java
│   │   ├── SupplyUpdateDto.java
│   │   ├── StockOperationDto.java
│   │   └── SupplyCategoryRequestDto.java
│   └── response/
│       ├── SupplyResponseDto.java
│       └── SupplyCategoryResponseDto.java
├── entity/
│   ├── Supply.java
│   └── SupplyCategory.java
├── enums/
│   └── UnitType.java
├── exception/
│   ├── GlobalExceptionHandler.java
│   └── ErrorResponse.java
├── repository/
│   ├── SupplyRepository.java
│   └── SupplyCategoryRepository.java
└── service/
    ├── SupplyService.java
    ├── SupplyServiceImpl.java
    ├── SupplyCategoryService.java
    └── SupplyCategoryServiceImpl.java
```

---

## Modelo de datos

### `supply_categories`
| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGSERIAL | PK |
| name | VARCHAR(100) | NOT NULL, UNIQUE |
| description | TEXT | nullable |
| created_at | TIMESTAMP | NOT NULL |
| updated_at | TIMESTAMP | NOT NULL |

### `supplies`
| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGSERIAL | PK |
| name | VARCHAR(150) | NOT NULL |
| category_id | BIGINT | FK → supply_categories, NOT NULL |
| unit | VARCHAR(10) | NOT NULL (enum: KG, G, L, ML, UNIT) |
| stock | DECIMAL(10,3) | NOT NULL, >= 0 |
| min_stock | DECIMAL(10,3) | NOT NULL, >= 0 |
| description | TEXT | nullable |
| brand | VARCHAR(100) | nullable |
| price | DECIMAL(10,2) | nullable, >= 0 |
| created_at | TIMESTAMP | NOT NULL |
| updated_at | TIMESTAMP | NOT NULL |
