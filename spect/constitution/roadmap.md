# Roadmap — FishControl

_Orden y estado de las features. Vista de "qué hay hecho, qué toca ahora y qué viene". Cada entrada apuntará a su carpeta en `features/`._

## Hecho ✅

1. **001 · Eureka Service Discovery** — Servidor de descubrimiento de microservicios; permite que los servicios se registren y se localicen entre sí sin configuración estática de URLs.
2. **002 · Gestión de usuarios y autenticación** — Login con JWT, roles (admin, técnico, propietario) y autorización por endpoint; base de seguridad para todos los demás módulos (`msvc-users`).
3. **003 · Gestión de insumos e inventario** — CRUD de insumos (alimentos, medicamentos, materiales), registro de entradas y salidas, y consulta de existencias actuales (`msvc-supplies`).

## Siguiente 🔜

4. **004 · Gestión de estanques y lotes** — Creación y administración de estanques, asignación de lotes de animales, registro de eventos diarios (alimentación, mortalidades, conversión alimenticia, novedades extraordinarias).

## Backlog / ideas 💡

_Sin comprometer ni ordenar del todo. Ideas que respetan la misión._

- **005 · Gestión de personal y turnos** — Alta de empleados, asignación de turnos, registro de horas trabajadas y cálculo de salarios.
- **006 · Dashboard de producción** — Panel de indicadores con gráficos: mortalidades por estanque, consumo acumulado, conversión alimenticia, evolución de lotes.
- **007 · Reportes exportables** — Generación de reportes en PDF/Excel de inventarios, eventos de estanques y nómina del período.
- **008 · Notificaciones y alertas** — Alertas configurables por umbral (stock mínimo de insumos, tasa de mortalidad elevada, turno sin registrar).
- **009 · API Gateway** — Punto de entrada único para el frontend; enrutamiento, rate-limiting y propagación de tokens entre microservicios.
- **010 · Auditoría y trazabilidad avanzada** — Log inmutable de cambios críticos (ajustes de inventario, edición de eventos pasados) con usuario y timestamp.
- **011 · App móvil / PWA para campo** — Versión optimizada para registro en dispositivos móviles sin conectividad permanente (modo offline con sincronización).

> Cada feature nueva se crea como `features/NNN-nombre-feature/` con `spec.md`, `plan.md` y `tasks.md` antes de tocar código.
