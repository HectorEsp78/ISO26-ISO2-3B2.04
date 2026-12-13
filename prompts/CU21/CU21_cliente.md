# CU21 · Cliente (uso de IA)

- **Herramienta:** Claude (asistente de IA), 13/12/2026.
- **Responsable que revisa:** Carla Dacuña Fernández.

## Prompt

> Implementa la lógica del cliente de CU21 en feature/CU21-cliente (servicio de red + lógica, sin lógica en presentacion) y las pantallas JavaFX, reutilizando lo que ya hay en el cliente. Misma entrega: parche, pasos, tests y comandos. Escribe los tests de CU21 a partir de la tabla de casos: cada test lleva el identificador de su caso en @DisplayName.

Contexto que se le dio al asistente:

- El diseño de CU21 (`docs/diseno/CU21/CU21_Diseno.md`, con 56 casos de prueba), las propuestas DEC-133 a DEC-136 (pendientes de aprobación) y el servidor de CU21 (#198).
- El cliente de CU11, que CU21 generaliza.
- Reglas de la profesora: reutilizar el código existente y no programar de más.

## Qué generó la IA

- `servicio`: `ServicioEstadisticasGlobales`, `ServicioEstadisticasGlobalesSocket` (reutiliza la conexión de `ServicioEstadisticasSocket`), `ServicioEstadisticasGlobalesEnMemoria` (reutiliza los datos de ejemplo de CU11) y `FabricaServicioEstadisticas.crearGlobales`.
- `logica`: `GestorEstadisticasGlobalesCliente` y las constantes nuevas de `MensajesEstadisticas`.
- `presentacion`: `PantallaEstadisticasGlobales` (+ FXML) y el rol provisional `administrador` en `AplicacionCliente`.
- Cambios mínimos en CU11: visibilidad de paquete en `GestorEstadisticasCliente` y `ServicioEstadisticasSocket`.
- 20 tests nuevos (CP-CU21-37 a 56), cada uno con su identificador en `@DisplayName`.

## Qué he revisado yo

- Que la pantalla no contiene lógica: solo muestra lo que devuelve `GestorEstadisticasGlobalesCliente`.
- Que los cambios en código de CU11 son solo de visibilidad y que los tests de CU11 siguen en verde.
- Que la pantalla funciona a mano en modo memoria (cuatro estadísticas, fechas no válidas, periodo sin datos) y que el rol `medico` no cambia.
- Que `mvn verify` pasa en local con cobertura de ramas ≥ 75 %.