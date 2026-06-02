# Plan de Construcción — msvc-user
**Proyecto:** FishControl Backend  
**Versión:** 1.0 — Mayo 2026

---

## 1. Contexto Técnico del Proyecto

### 1.1 Infraestructura existente

| Componente | Tecnología | Estado |
|---|---|---|
| Proyecto padre | Maven multi-módulo (`ai.raics:FishControl:1.0-SNAPSHOT`) | Activo |
| Servidor de descubrimiento | Spring Cloud Netflix Eureka Server — Puerto 8761 | ✅ Activo |
| Módulo msvc-eureka | Spring Boot 3.5.14 + Spring Cloud 2025.0.0 | ✅ Activo |
| Base de datos usuarios | PostgreSQL local — BD: `fishcontrol_users` | ✅ Creada |
| Módulo msvc-user | Spring Boot 3.5.14 + Spring Cloud 2025.0.0 | 🔧 En construcción |

### 1.2 Configuración de msvc-user

**Dependencias clave (pom.xml):**
- `spring-boot-starter-web`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-security`
- `spring-boot-starter-oauth2-resource-server`
- `spring-boot-starter-validation`
- `spring-cloud-starter-netflix-eureka-client`
- `postgresql` (runtime)
- `lombok` (optional)
- `spring-boot-maven-plugin 3.5.14`

**Parent del pom.xml:**
```xml
<parent>
    <groupId>ai.raics</groupId>
    <artifactId>FishControl</artifactId>
    <version>1.0-SNAPSHOT</version>
    <relativePath>../pom.xml</relativePath>
</parent>
```

**application.properties (referencia):**
```properties
spring.application.name=msvc-user
server.port=8001

spring.datasource.url=jdbc:postgresql://localhost:5432/fishcontrol_users
spring.datasource.username=postgres
spring.datasource.password=tu_contraseña
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect

eureka.client.service-url.defaultZone=http://localhost:8761/eureka/

spring.security.oauth2.resourceserver.jwt.issuer-uri=https://{tu-dominio}.auth0.com/
spring.security.oauth2.resourceserver.jwt.audiences={tu-audience-de-auth0}
```

### 1.3 Estrategia de autenticación

La autenticación se delega completamente a **Auth0** como proveedor de identidad externo. `msvc-user` actúa como **OAuth2 Resource Server**: valida tokens JWT emitidos por Auth0 en cada request protegido. No gestiona contraseñas ni sesiones propias.

- Auth0 emite tokens JWT firmados con **RS256**.
- `msvc-user` valida firma y claims usando `spring-boot-starter-oauth2-resource-server`.
- El claim `sub` de Auth0 es el identificador único del usuario externo.
- El registro local en PostgreSQL se hace en el primer login (**patrón Just-In-Time provisioning**).
- Los roles/permisos se leen desde el claim personalizado de Auth0 (ej: `permissions`).

---

## 2. Historias de Usuario

### HU-01 — Registro y sincronización de usuario desde Auth0

**Descripción:**  
Como sistema, cuando un usuario se autentica por primera vez con Auth0, debo crear automáticamente su perfil local en PostgreSQL (Just-In-Time provisioning), asociando el `sub` de Auth0 con los datos del usuario.

**Criterios de Aceptación:**
- El endpoint `POST /api/users/sync` acepta un JWT válido de Auth0.
- Si el usuario no existe (por `auth0Id`), se crea un registro en la tabla `users`.
- Si el usuario ya existe, se actualiza `email` y `nombre` si difieren.
- La respuesta es `200 OK` con el `UserDTO` completo.
- El campo `auth0Id` se almacena como `VARCHAR` único y no nulo.
- El campo `createdAt` se establece automáticamente con la fecha actual.
- El campo `updatedAt` se actualiza en cada sincronización.

**Criterios de Rechazo:**
- Se acepta un token JWT inválido, expirado o sin firma RS256.
- Se crean registros duplicados para el mismo `auth0Id`.
- Se expone el `auth0Id` en respuestas públicas no autorizadas.
- El endpoint es accesible sin autenticación.
- Se lanza excepción no controlada si Auth0 no devuelve el claim `sub`.

**Dependencias:** Configuración Auth0 en `application.properties`. Entidad `User` creada.

---

### HU-02 — Consulta del perfil del usuario autenticado

**Descripción:**  
Como usuario autenticado, quiero consultar mi propio perfil con `GET /api/users/me` para ver mis datos registrados en el sistema.

**Criterios de Aceptación:**
- El endpoint `GET /api/users/me` requiere JWT válido de Auth0.
- Se extrae el `auth0Id` del claim `sub` del token.
- Se retorna el `UserDTO` con `id`, `auth0Id`, `email`, `nombre`, `roles` y fechas.
- La respuesta es `200 OK` si el usuario existe localmente.
- Si el usuario no existe localmente, se retorna `404` con mensaje descriptivo.
- El endpoint no expone campos sensibles (password, tokens internos).

**Criterios de Rechazo:**
- Se retornan datos de otro usuario diferente al dueño del token.
- El endpoint responde sin validar el JWT.
- Se expone el stack trace en la respuesta de error.
- El campo `auth0Id` es modificable desde este endpoint.

**Dependencias:** HU-01 completada.

---

### HU-03 — Actualización de datos del perfil

**Descripción:**  
Como usuario autenticado, quiero actualizar mis datos de perfil (nombre, teléfono, etc.) mediante `PUT /api/users/me` sin poder modificar mi `auth0Id` ni mi email primario.

**Criterios de Aceptación:**
- El endpoint `PUT /api/users/me` acepta un `UpdateUserDTO` con campos editables.
- Solo el dueño del token puede modificar su propio perfil.
- Los campos `auth0Id` y `email` no son modificables desde este endpoint.
- El campo `updatedAt` se actualiza automáticamente.
- Se validan los campos con Bean Validation (`@NotBlank`, `@Size`, etc.).
- La respuesta es `200 OK` con el `UserDTO` actualizado.
- Errores de validación retornan `400 Bad Request` con detalle por campo.

**Criterios de Rechazo:**
- Un usuario puede modificar el perfil de otro usuario.
- Se permite cambiar `auth0Id` o `email` desde este endpoint.
- Se persisten campos con valores inválidos (nombre vacío, teléfono con letras).
- El endpoint responde `200` sin haber persistido los cambios.

**Dependencias:** HU-02 completada.

---

### HU-04 — Asignación y consulta de roles (solo administrador)

**Descripción:**  
Como administrador, quiero poder consultar y asignar roles a usuarios mediante `GET /api/users/{id}/roles` y `PUT /api/users/{id}/roles` para gestionar permisos dentro del sistema.

**Criterios de Aceptación:**
- `GET /api/users/{id}/roles` retorna la lista de roles del usuario.
- `PUT /api/users/{id}/roles` acepta una lista de roles válidos y los persiste.
- Solo usuarios con rol `ADMIN` (claim de Auth0) pueden acceder a estos endpoints.
- Se valida que los roles enviados pertenezcan al conjunto permitido.
- Se retorna `403 Forbidden` si el usuario autenticado no tiene rol `ADMIN`.
- Se retorna `404` si el `userId` no existe.
- Los cambios de rol quedan registrados con `updatedAt`.

**Criterios de Rechazo:**
- Un usuario sin rol `ADMIN` puede modificar roles.
- Se asignan roles no definidos en el sistema.
- Se puede eliminar el rol `ADMIN` del propio administrador autenticado.
- El endpoint es accesible sin autenticación.

**Dependencias:** HU-01 completada. Roles definidos en Auth0 y sincronizados.

---

### HU-05 — Listado paginado de usuarios (solo administrador)

**Descripción:**  
Como administrador, quiero consultar el listado de todos los usuarios registrados con `GET /api/users?page=0&size=20` con paginación y filtros básicos.

**Criterios de Aceptación:**
- El endpoint `GET /api/users` acepta parámetros `page`, `size` y `sort`.
- Solo accesible con rol `ADMIN`.
- La respuesta incluye `Page<UserDTO>` con `totalElements`, `totalPages`, `content`.
- Soporta filtro por email (parámetro `?email=`) con búsqueda parcial.
- Soporta filtro por rol (parámetro `?role=`).
- El tamaño máximo de página es 100 registros.
- Los campos sensibles no se exponen en el listado.

**Criterios de Rechazo:**
- Un usuario sin `ADMIN` puede ver el listado.
- Se retornan más de 100 registros por página.
- Se exponen campos sensibles en el listado.
- El endpoint es accesible sin autenticación.
- La respuesta no es paginada (retorna lista plana sin metadatos).

**Dependencias:** HU-01 y HU-04 completadas.

---

### HU-06 — Registro del microservicio en Eureka

**Descripción:**  
Como sistema, `msvc-user` debe registrarse automáticamente en el servidor Eureka al iniciar, para que otros microservicios puedan descubrirlo por nombre.

**Criterios de Aceptación:**
- Al iniciar, `msvc-user` aparece como instancia registrada en `http://localhost:8761`.
- El nombre registrado es `MSVC-USER`.
- El health check de Eureka reporta `UP`.
- La configuración usa `eureka.client.service-url.defaultZone`.
- La instancia se da de baja de Eureka al detener el servicio.

**Criterios de Rechazo:**
- `msvc-user` no aparece en el dashboard de Eureka después de iniciar.
- El servicio se registra con un nombre diferente al esperado.
- El health check reporta `DOWN` con el servicio funcionando.
- El servidor Eureka no estaba activo y `msvc-user` falla al iniciar (debe reintentar).

**Dependencias:** Servidor Eureka activo en puerto 8761.

---

## 3. Modelo de Datos

### 3.1 Entidad `User` — tabla `users`

| Campo | Tipo SQL | Restricciones | Descripción |
|---|---|---|---|
| `id` | `BIGSERIAL` | PK, NOT NULL | Identificador interno |
| `auth0_id` | `VARCHAR(255)` | UNIQUE, NOT NULL | ID de Auth0 (claim `sub`) |
| `email` | `VARCHAR(255)` | UNIQUE, NOT NULL | Email del usuario |
| `name` | `VARCHAR(255)` | NOT NULL | Nombre completo |
| `phone` | `VARCHAR(50)` | NULLABLE | Teléfono de contacto |
| `roles` | `VARCHAR[]` | NOT NULL, DEFAULT `'{}'` | Array de roles |
| `active` | `BOOLEAN` | NOT NULL, DEFAULT `true` | Estado del usuario |
| `created_at` | `TIMESTAMP` | NOT NULL | Fecha de creación |
| `updated_at` | `TIMESTAMP` | NOT NULL | Última actualización |

### 3.2 DTOs requeridos

| DTO | Campos | Uso |
|---|---|---|
| `UserDTO` | id, auth0Id, email, name, phone, roles, active, createdAt, updatedAt | Respuesta general |
| `UpdateUserDTO` | name, phone | Actualización de perfil (HU-03) |
| `SyncUserDTO` | auth0Id, email, name | Sincronización desde Auth0 (HU-01) |
| `RolesDTO` | roles (List\<String\>) | Asignación de roles (HU-04) |

---

## 4. Especificación de Endpoints

| Método | Endpoint | Acceso | HU | Descripción |
|---|---|---|---|---|
| `POST` | `/api/users/sync` | Autenticado | HU-01 | Sincroniza usuario desde Auth0 |
| `GET` | `/api/users/me` | Autenticado | HU-02 | Retorna perfil del usuario autenticado |
| `PUT` | `/api/users/me` | Autenticado | HU-03 | Actualiza perfil propio |
| `GET` | `/api/users` | ADMIN | HU-05 | Lista paginada de usuarios |
| `GET` | `/api/users/{id}/roles` | ADMIN | HU-04 | Consulta roles de un usuario |
| `PUT` | `/api/users/{id}/roles` | ADMIN | HU-04 | Asigna roles a un usuario |

---

## 5. Configuración Auth0 + JWT

### 5.1 SecurityConfig requerida

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/api/users").hasRole("ADMIN")
                .requestMatchers("/api/users/{id}/roles").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt ->
                    jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())
                )
            );
        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        // Extraer roles desde el claim 'permissions' de Auth0
        JwtGrantedAuthoritiesConverter converter = new JwtGrantedAuthoritiesConverter();
        converter.setAuthoritiesClaimName("permissions");
        converter.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(converter);
        return jwtConverter;
    }
}
```

### 5.2 Claims esperados del token Auth0

| Claim | Valor esperado | Uso en msvc-user |
|---|---|---|
| `sub` | `auth0\|xxxxxxxx` | Identificador único del usuario (`auth0Id`) |
| `email` | `usuario@email.com` | Email para sincronización |
| `name` | `Nombre Apellido` | Nombre para sincronización |
| `permissions` | `["read:users","admin"]` | Roles del sistema (configurar en Auth0) |

---

## 6. Orden de Construcción Sugerido

1. Crear entidad `User` con JPA (`@Entity`, `@Table`, campos según sección 3.1).
2. Crear `UserRepository` extendiendo `JpaRepository`.
3. Crear DTOs: `UserDTO`, `UpdateUserDTO`, `SyncUserDTO`, `RolesDTO`.
4. Configurar `SecurityConfig` con OAuth2 Resource Server y JWT converter.
5. Implementar `UserService` con lógica de sincronización (HU-01).
6. Implementar `UserController` con endpoints `/api/users/sync` y `/api/users/me`.
7. Agregar endpoints de actualización y roles (HU-03 y HU-04).
8. Agregar endpoint de listado paginado (HU-05).
9. Verificar registro en Eureka (HU-06).
10. Crear tests de integración con `@SpringBootTest` y tokens mock de Auth0.

---

*FishControl Backend — Plan msvc-user v1.0 — Mayo 2026*
