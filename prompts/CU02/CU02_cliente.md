# CU02 · Implementación del cliente (uso de IA)

- **Herramienta:** Claude (asistente de IA), 07/12/2026.
- **Responsable:** Carla Dacuña Fernández. Revisión: pendiente de asignar.

## Prompt

> Implementa la lógica del cliente de CU02 en feature/CU02-cliente (servicio de red + lógica, sin lógica en presentacion) y las pantallas JavaFX, reutilizando lo que ya hay en el cliente. Misma entrega: parche, pasos, tests y comandos.

Contexto: cliente JavaFX de CU02 con la misma estructura que CU03 y CU09 (servicio por sockets y en memoria, fábrica, gestor sin JavaFX para poder probarlo, pantalla FXML), DEC-059, DEC-060 y DEC-107.

## Qué se generó

- `servicio`: `ServicioNotificaciones`, `ServicioNotificacionesSocket`, `ServicioNotificacionesEnMemoria`, `FabricaServicioNotificaciones`, `ExcepcionNotificaciones`.
- `logica`: `GestorNotificacionesCliente`, `ResultadoNotificaciones`, `MensajesNotificaciones`, `FormatosNotificaciones`.
- `presentacion`: `PantallaNotificaciones` + `PantallaNotificaciones.fxml`, `TareaNotificaciones`, y en `AplicacionCliente` la pestaña «Mis notificaciones (CU02)» del rol `paciente` y la pantalla `notificaciones`.
- Pruebas: `GestorNotificacionesClienteTest`, `FormatosNotificacionesTest`, `FabricaServicioNotificacionesTest`, `ServicioNotificacionesEnMemoriaTest`, `ServicioNotificacionesSocketTest` (casos CP-CU02-27 a 30 y 80 a 100).

## Qué he revisado yo

- Que la pantalla funciona en modo memoria y contra el servidor.
- Que las notificaciones sin leer se distinguen de las leídas y los mensajes que ve el paciente.
- `mvn verify` en verde en local.
