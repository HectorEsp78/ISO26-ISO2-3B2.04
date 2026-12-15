# CU20 · Implementación del cliente (uso de IA)

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable que revisa:** Álvaro Braojos Martín.

## Prompt

> Lo que tú veas mejor (alcance «Gestionar integraciones»).

Contexto: pantalla JavaFX de CU20 según DEC-158, con la misma estructura que CU17 (gestor, servicio por sockets, servicio
en memoria y fábrica), como pestaña «Sistemas externos (CU20)» de la ventana del administrador.

## Qué se generó

- `presentacion`: `PantallaIntegraciones` (+ `PantallaIntegraciones.fxml`), `TareaIntegracion` y la pestaña nueva en `AplicacionCliente`
  (también `-Dradiodiagnostico.pantalla=integraciones`).
- `logica`: `GestorIntegracionesCliente`, `ResultadoIntegracion`, `MensajesIntegracion` y `FormatosIntegracion`.
- `servicio`: `ServicioIntegracion`, `ServicioIntegracionSocket`, `ServicioIntegracionEnMemoria`, `FabricaServicioIntegracion`
  y `ExcepcionServicioIntegracion`.
- Pruebas: `GestorIntegracionesClienteTest`, `MensajesYFormatosIntegracionTest`, `FabricaServicioIntegracionTest`,
  `ServicioIntegracionEnMemoriaTest` y `ServicioIntegracionSocketTest`.

## Qué he revisado yo

- Que la pantalla no tiene lógica y que los mensajes y campos marcados son los de la ficha.
- La pantalla en modo memoria: alta, modificación, activar/desactivar y probar conexión (correcta y fallida).
- `mvn verify` en verde en local.
