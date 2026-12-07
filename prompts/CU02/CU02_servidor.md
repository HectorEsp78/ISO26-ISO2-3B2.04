# CU02 · Implementación del servidor (uso de IA)

- **Herramienta:** Claude (asistente de IA), 07/12/2026.
- **Responsable:** Carla Dacuña Fernández. Revisión: pendiente de asignar.

## Prompt

> Implementa el servidor de CU02 en feature/CUxx-servidor desde develop según las DEC-103 a la 107 aprobadas. Reutiliza lo existente (ManejadorPeticiones, ScriptSql, FabricaConexiones, helpers de Operaciones…) y extrae lo duplicado a una clase común solo si no toca código de otro compañero sin avisar. Dame un parche aplicable con git apply, la sección SQL, y los pasos exactos: rama, aplicar, mvn verify, commits con (#n), push y PR con Closes #101 y Refs #100.

Contexto: servidor con la misma estructura que CU09, CU12 y CU13 (sockets, `ManejadorPeticiones`, JDBC puro, H2 en modo MySQL para las pruebas), DEC-039, DEC-057, DEC-069, DEC-093 y DEC-103 a DEC-107.

## Qué se generó

- `comun`: `Notificacion`, `TipoNotificacion`, `EstadoNotificacion`, `ProtocoloNotificaciones` y el código de error `NOTIFICACION_NO_ENCONTRADA`.
- `servidor.notificaciones`: `INotificacionService`, `NotificacionService` (también implementa `INotificador` de CU09), `NotificacionDAO`, `PlantillasNotificacion`, `ICanalNotificacion` y `CanalNotificacionSimulado`, `PlanificadorAvisos` y `NotificacionException`.
- `servidor.red`: `OperacionesNotificaciones`; en `Servidor`, el cableado que sustituye `NotificadorSimulado`.
- `01_esquema.sql`: tabla `notificacion`.
- Pruebas unitarias y de integración (casos CP-CU02-01 a 26, 31 y 32 a 73).

## Qué he revisado yo

- Que el servicio reutiliza `ICitaService`, `ICatalogoPruebas` y `ComprobacionPaciente` sin cambiar CU06, CU12 ni CU13.
- Que un fallo del envío no bloquea la finalización del informe (RN-06).
- `mvn verify` en verde en local (574 tests en `servidor`) y JaCoCo cumplido.
