# CU22 · Implementación del cliente

- **Herramienta:** Claude (asistente de IA), 08/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> ahora quiero que como hemos hecho con el CU10, ahora lo hagas pero para el CU22 […] empieza a hacer todo como en el CU10

Contexto que se le dio al asistente:

- Implementar el cliente de CU22 con la estructura en capas de CU02 y CU10 (DEC-059, DEC-107 y DEC-116): pantalla JavaFX sin lógica, clase de control y servicio con implementaciones por sockets y en memoria.
- Reutilizar el protocolo y el validador de `comun`, de modo que el cliente compruebe la forma de los datos con las mismas reglas que el servidor.
- El formulario se construye con los datos que define cada tipo de operación, para que un tipo nuevo no obligue a cambiar la pantalla.
- Java 21, Maven, JavaFX, JUnit, cobertura de ramas mínima del 75 % (el paquete `presentacion` queda excluido).

## Qué se generó

`ServicioOperaciones` con `ServicioOperacionesSocket` y `ServicioOperacionesEnMemoria`, `FabricaServicioOperaciones`, `ExcepcionServicioOperaciones`, `GestorOperacionesCliente`, `ResultadoOperaciones`, `MensajesOperaciones`, `FormatosOperaciones`, la pantalla JavaFX `PantallaOperaciones` (lista, formulario, guardar, confirmar y descartar) y su pestaña en el menú administrativo de `AplicacionCliente`; pruebas JUnit de la lógica y los servicios.

## Qué he revisado yo

`mvn verify` en verde y la pantalla abierta en modo sin servidor (`-Dradiodiagnostico.modo=memoria`).
