# CU03 · Implementación del cliente (uso de IA)

- **Herramienta:** Claude (asistente de IA), 07/12/2026.
- **Responsable que revisa:** Álvaro Braojos Martín.

## Prompt

> Vale, vamos a hacer mi issue que me toca ahora como hicimos con el otro.

Contexto: cliente JavaFX de CU03 con la misma estructura que CU10 (servicio por sockets y en memoria,
fábrica, gestor sin JavaFX para poder probarlo, pantalla FXML), DEC-059 y DEC-060.

## Qué se generó

- `servicio`: `ServicioHistorial`, `ServicioHistorialSocket`, `ServicioHistorialEnMemoria`, `FabricaServicioHistorial`,
  `ExcepcionServicioHistorial`.
- `logica`: `GestorHistorialCliente`, `ResultadoHistorial`, `MensajesHistorial`, `FormatosHistorial`.
- `presentacion`: `PantallaHistorial` + `PantallaHistorial.fxml`, `TareaHistorial`, y en `AplicacionCliente` el rol
  `paciente` y la pantalla `historial`.
- Pruebas: `GestorHistorialClienteTest`, `MensajesYFormatosHistorialTest`, `ServicioHistorialSocketTest`,
  `ServicioHistorialEnMemoriaTest`, `FabricaServicioHistorialTest`.

## Qué he revisado yo

- Que la pantalla funciona en modo memoria y contra el servidor.
- Los mensajes que ve el paciente.
- `mvn verify` en verde en local.
