# Tech stack y convenciones — FishControl

_Cómo está construido el proyecto y las reglas que todo el código debe respetar. Es la referencia técnica que ningún plan de feature debería contradicir._

## Tecnologías

### Backend
- **Lenguaje:** Java 17 (LTS)
- **Framework:** Spring Boot 3.x
- **Arquitectura:** Microservicios con Spring Cloud
- **Service Discovery:** Netflix Eureka (`msvc-eureka`)
- **Seguridad:** Spring Security + JWT (RS256 recomendado)
- **Base de datos:** PostgreSQL (una base por microservicio — isolación de datos)
- **ORM:** Spring Data JPA + Hibernate
- **Validación:** Jakarta Bean Validation (`@Valid`, `@NotNull`, etc.)
- **Documentación API:** SpringDoc OpenAPI (Swagger UI)
- **Tests:** JUnit 5 + Mockito + Spring Boot Test

### Frontend
- **Lenguaje:** TypeScript (estricto, `strict: true` en `tsconfig`)
- **Framework:** Next.js 14+ (App Router)
- **UI:** React 18+
- **Estilos:** Tailwind CSS
- **Gestión de estado / datos remotos:** TanStack Query (React Query)
- **Gestor de paquetes:** Bun (usar `bun install`, `bun add`, `bun remove`; no usar npm ni yarn)
- **HTTP client:** Axios (con interceptores para adjuntar JWT)
- **Gráficos (dashboard):** Recharts o Chart.js
- **Tests:** Vitest + React Testing Library

---

## Microservicios actuales

| Servicio | Puerto local | Responsabilidad |
|---|---|---|
| `msvc-eureka` | 8761 | Service Discovery — todos los servicios se registran aquí |
| `msvc-users` | 8081 | Autenticación (login), emisión de JWT, gestión de usuarios y roles |
| `msvc-supplies` | 8082 | Inventario de insumos: entradas, salidas, existencias |

> Cada nuevo microservicio debe registrarse en Eureka y exponer `/actuator/health`.

---

## Archivos / módulos clave

### Backend (por microservicio)
```
msvc-<nombre>/
├── src/main/java/.../
│   ├── controller/     # Endpoints REST (@RestController)
│   ├── service/        # Lógica de negocio (@Service)
│   ├── repository/     # Acceso a datos (JpaRepository)
│   ├── model/          # Entidades JPA (@Entity)
│   ├── dto/            # Objetos de transferencia (request/response)
│   └── config/         # Configuración (seguridad, beans, Eureka)
└── src/main/resources/
    └── application.yml # Config del servicio
```

### Frontend
```
fishcontrol-web/
├── app/                # Rutas (App Router de Next.js)
│   ├── (auth)/         # Grupo de rutas públicas (login)
│   └── (dashboard)/    # Grupo de rutas protegidas
├── components/         # Componentes reutilizables
│   ├── ui/             # Componentes base (botones, inputs, tablas)
│   └── features/       # Componentes específicos de cada módulo
├── lib/
│   ├── api/            # Clientes Axios por microservicio
│   └── hooks/          # Custom hooks (useAuth, useInventory…)
├── types/              # Tipos TypeScript globales
└── public/             # Assets estáticos
```

---

## Comandos

### Backend (por microservicio)
```bash
# Compilar y ejecutar en local
./mvnw spring-boot:run

# Ejecutar tests
./mvnw test

# Build para producción
./mvnw clean package -DskipTests

# Levantar todos los servicios con Docker Compose
docker-compose up --build
```

### Frontend
```bash
# Entorno de desarrollo
bun dev

# Ejecutar tests
bun test

# Lint
bun run lint

# Build producción
bun run build
```

---

## Modelo de datos / dominio

> Solo lo no obvio: invariantes, mecánicas especiales, reglas de negocio.

- **`Lote`** — Grupo de animales de una misma especie/siembra asignado a un estanque. Un estanque puede tener un solo lote activo a la vez. Al cosechar, el lote se cierra y queda en estado `FINALIZADO`.
- **`EventoEstanque`** — Registro diario por estanque. Tiene un `tipo` (ALIMENTACION, MORTALIDAD, CONVERSION, NOVEDAD). No se puede eliminar, solo corregir con un evento de tipo AJUSTE que referencia al original (trazabilidad).
- **`ConversionAlimenticia`** — Se calcula como `kg_alimento_consumido / kg_biomasa_ganada`. Es un campo calculado; no se persiste directamente sino que se deriva de los eventos de alimentación y pesajes.
- **`Insumo`** — Tiene `stock_actual` que es la suma de entradas menos salidas. Nunca se modifica directamente: siempre mediante `MovimientoInventario`.
- **`MovimientoInventario`** — Inmutable tras creación. Tipo: ENTRADA o SALIDA. El campo `motivo` es obligatorio.
- **`Usuario`** — Rol único por usuario: `ADMIN`, `TECNICO`, `PROPIETARIO`. El JWT incluye el rol en los claims para autorización en el frontend.
- **`Turno`** — Asociado a un empleado. Tiene `inicio`, `fin` y `horas_efectivas` calculadas. Si `fin` es null, el turno está en curso.

---

## Convenciones

### Nombrado
- **Java:** `camelCase` para variables y métodos; `PascalCase` para clases; `UPPER_SNAKE_CASE` para constantes y enums.
- **TypeScript/React:** `camelCase` para variables y funciones; `PascalCase` para componentes y tipos; `kebab-case` para nombres de archivos de componentes.
- **Endpoints REST:** en inglés, sustantivos en plural: `/api/v1/supplies`, `/api/v1/ponds`, `/api/v1/batches`.
- **Base de datos:** `snake_case` para nombres de tablas y columnas (`stock_actual`, `fecha_registro`).

### Estructura de respuesta REST
Todas las respuestas siguen el mismo envelope:
```json
{
  "success": true,
  "data": { ... },
  "message": "Operación exitosa",
  "timestamp": "2025-01-01T10:00:00Z"
}
```
Los errores retornan `success: false` con `errors: [{ field, message }]`.

### Seguridad
- El JWT se emite en `msvc-users` y se valida en cada microservicio de forma independiente (sin llamadas entre servicios para validar token).
- El token viaja en el header `Authorization: Bearer <token>`.
- Los endpoints públicos (solo `/auth/login` y `/actuator/health`) se declaran explícitamente en la config de Spring Security; todo lo demás requiere autenticación.

### Manejo de errores (Backend)
- Usar `@RestControllerAdvice` con un `GlobalExceptionHandler` por microservicio.
- Nunca exponer stack traces al cliente; loggear en servidor.
- Códigos HTTP semánticos: 200 OK, 201 Created, 400 Bad Request, 401 Unauthorized, 403 Forbidden, 404 Not Found, 409 Conflict, 500 Internal Server Error.

### Tests
- **Backend:** tests de unidad para la capa `service/`; tests de integración con `@SpringBootTest` para los flujos críticos. Cobertura mínima esperada: 70% en servicios.
- **Frontend:** un test por componente de feature que valide el happy path. Los componentes UI base se consideran estables y no requieren test obligatorio.

### Idioma del contenido
- **Código (variables, métodos, clases):** inglés.
- **Mensajes de usuario, labels, comentarios de negocio:** español.
- **Commits:** español, formato imperativo: `agrega validación de stock mínimo`.

---

## Estilo visual (Frontend)

- **Sistema de color:** paleta azul-verde (evoca agua/acuicultura). Definir tokens CSS en `tailwind.config.ts` (`primary`, `secondary`, `danger`, `success`, `neutral`).
- **Tipografía:** Inter (Google Fonts) como fuente principal; monoespaciada para valores numéricos en tablas y dashboard.
- **Layout:** sidebar fijo en desktop + topbar; en mobile el sidebar colapsa a bottom navigation.
- **Breakpoints:** `sm` 640px, `md` 768px, `lg` 1024px, `xl` 1280px (estándar Tailwind).
- **Tablas de datos:** siempre paginadas del lado del servidor (parámetros `page` y `size` en la query).

---

## Límites duros

- **No subir credenciales ni `.env*` al repositorio.** Las variables de entorno sensibles (DB URL, JWT secret, etc.) van en `.env.local` (frontend) o variables de entorno del servidor/Docker (backend).
- **No saltarse Eureka.** Los microservicios no deben llamarse por IP/puerto hardcodeado; toda comunicación inter-servicios pasa por el service discovery.
- **No modificar `msvc-eureka` ni su configuración** sin validar que todos los servicios registrados siguen funcionando.
- **No usar npm ni yarn en el frontend.** El gestor de paquetes es Bun exclusivamente; no commitear `package-lock.json` ni `yarn.lock`.
- **No crear lógica de negocio en los controllers.** Los controllers solo orquestan; la lógica va en los servicios.
- **No mezclar responsabilidades entre microservicios.** Si un servicio necesita datos de otro, se define un endpoint claro; no se accede directamente a la base de datos ajena.
