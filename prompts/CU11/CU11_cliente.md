# CU11 · Implementación del cliente (uso de IA)

- **Herramienta:** Claude (asistente de IA), 12/12/2026.
- **Responsable que revisa:** Álvaro Braojos Martín.

## Prompt

> Vamos a hacerlo como los demás.

Contexto: cliente JavaFX de CU11 según DEC-132, con la misma estructura que CU16 (pantalla sin lógica, gestor,
servicio por sockets y en memoria) y una pestaña nueva en la ventana del médico.

## Qué se generó

- `presentacion`: `PantallaEstadisticas` (+ `PantallaEstadisticas.fxml`), `TareaEstadisticas` y la pestaña «Mis estadísticas (CU11)» en `AplicacionCliente`.
- `logica`: `GestorEstadisticasCliente`, `ResultadoEstadisticas`, `MensajesEstadisticas` y `FormatosEstadisticas`.
- `servicio`: `ServicioEstadisticas`, `ServicioEstadisticasSocket`, `ServicioEstadisticasEnMemoria`, `FabricaServicioEstadisticas` y `ExcepcionServicioEstadisticas`.
- `cliente/pom.xml`: se pasa `-Dradiodiagnostico.medico` a `javafx:run` y se añade la pantalla `estadisticas` al comentario.
- Pruebas: `GestorEstadisticasClienteTest`, `MensajesYFormatosEstadisticasTest`, `FabricaServicioEstadisticasTest`,
  `ServicioEstadisticasEnMemoriaTest` y `ServicioEstadisticasSocketTest` (con `ServidorSimuladoEstadisticas`).

## Qué he revisado yo

- La pantalla, a mano, en modo memoria y contra el servidor.
- Que los mensajes de error marcan el campo correcto y que la línea «Total» y los porcentajes cuadran.
- `mvn verify` en verde en local.
