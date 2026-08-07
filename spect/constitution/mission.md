# Misión

## Qué construimos

**FishControl** es una aplicación web para la administración integral de granjas piscícolas, que permite gestionar desde los inventarios de insumos y el manejo de estanques hasta el control de personal y la visualización estadística de la producción, todo en un solo lugar.

_Piezas principales del producto:_

1. **Gestión de inventarios** — Control de entradas, salidas y existencias de insumos (alimentos, medicamentos, materiales) en la granja.
2. **Gestión de estanques y lotes** — Registro de lotes de animales por estanque con sus eventos diarios: alimentación, mortalidades, consumos, conversiones alimenticias y eventos extraordinarios.
3. **Gestión de personal** — Administración de empleados, turnos, horas trabajadas y liquidación de salarios.
4. **Dashboard de producción** — Panel con gráficos e indicadores clave: mortalidades por estanque, consumos, conversiones alimenticias y otros estadísticos de producción.

## Para quién

- **Administrador de granja piscícola** — Necesita visibilidad completa de la producción, el inventario y el personal para tomar decisiones oportunas.
- **Operario / técnico de campo** — Registra los eventos diarios de estanques (alimentaciones, mortalidades, novedades) desde la aplicación.
- **Propietario o inversionista** — Consulta el dashboard para evaluar el desempeño productivo y económico de la granja.

## Principios

- **Trazabilidad completa** — Cada evento (consumo, mortalidad, novedad) queda registrado con fecha, responsable y estanque, garantizando auditoría y análisis histórico.
- **Operación primero** — La interfaz prioriza el flujo de registro diario: rápido, sin fricciones y apto para uso en campo.
- **Datos accionables** — El dashboard no es decorativo; cada métrica debe orientar una decisión concreta (ajuste de ración, revisión sanitaria, cálculo de costos).
- **Modularidad de microservicios** — Cada dominio (insumos, usuarios, lotes, personal) vive en su propio servicio; escalar o reemplazar uno no afecta al resto.
- **Seguridad por roles** — El acceso a módulos y operaciones se controla según el rol del usuario (admin, técnico, propietario).

## Qué NO es

- **No es un ERP general** — No gestiona contabilidad, facturación, cartera de clientes ni procesos ajenos a la operación piscícola.
- **No es una plataforma multi-tenant pública** — Está pensado para operar dentro de una granja o empresa piscícola específica, no como SaaS abierto a cualquier productor.
- **No reemplaza al veterinario o biólogo** — Registra eventos sanitarios, pero no diagnostica ni prescribe tratamientos.
