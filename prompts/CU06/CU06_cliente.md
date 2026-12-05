# CU06 · Implementación del cliente (issue #53)

- **Herramienta:** Claude (asistente de IA), 02/12/2026.
- **Responsable:** Pablo Pardo Sánchez.

## Prompt

> Vale, el servidor de CU06 ya está fusionado; vamos ahora con el cliente JavaFX.

Contexto que se le dio al asistente:

- Implementar el cliente de CU06 Solicitar prueba diagnóstica siguiendo el diseño aprobado
  (DEC-086 en `DECISIONS.md`), con la misma estructura que los clientes de CU12, CU13 y CU10:
  pantallas JavaFX sin lógica, una clase de control y un servicio con implementación por sockets
  y otra en memoria (DEC-059 y DEC-060).
- Reutilizar el protocolo, las validaciones y los códigos de error del módulo `comun`, de modo que
  el cliente valide con las mismas reglas que el servidor.
- Mostrar los requisitos del tipo de prueba (preparación, contraste y consentimiento) antes de
  confirmar y conservar lo introducido si falla la operación (CA-07 y FA-07).
- Java 21, Maven, JavaFX, JUnit, cobertura de ramas mínima del 75 % (el paquete `presentacion`
  queda excluido).

## Qué se generó

En `servicio`: `ServicioSolicitudes`, `ServicioSolicitudesSocket`, `ServicioSolicitudesEnMemoria`,
`FabricaServicioSolicitudes` y `ExcepcionServicioSolicitudes`. En `logica`:
`GestorSolicitudesCliente`, `MensajesSolicitudes`, `FormatosSolicitudes` y `ResultadoSolicitudes`.
En `presentacion`: `PantallaSolicitudes` y `TareaSolicitudes` con su FXML, y la opción de arranque
en `AplicacionCliente`. Pruebas JUnit de la lógica y de los servicios. El código se revisó, se
probó con `mvn verify` y se abrió la pantalla en modo sin servidor.
