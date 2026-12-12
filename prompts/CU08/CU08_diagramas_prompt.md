# CU08 · Diagramas de análisis y diseño (uso de IA)

**Herramienta:** Claude (asistente de IA)
**Fecha:** 07/12/2026
**Autor que revisa:** Héctor Espinosa Navarro

## Prompt utilizado
> Ahora haz los diagramas del CU08 en la rama feature/CU08-diagramas.

Contexto que se le dio al asistente:
- La profesora pide para cada caso de uso: análisis (diagrama de clases y de secuencia) y diseño (diagrama de clases, de secuencia y mockup), según la DEC-094.
- Seguir el formato de los diagramas de CU12 (`docs/diagramas/CU12/`) y la especificación de CU08 (`docs/casos-de-uso/CU08/`).
- Rama `feature/CU08-diagramas`.

## Decisiones que tomé cuando la IA preguntó
- Poner la lógica del servidor en un servicio nuevo (`IGestionSolicitudesService` / `GestionSolicitudesService`) que usa `ISolicitudService` (CU06), `ICitaService` (CU13) e `ICatalogoPruebas` sin modificarlos.
- Cancelar la cita de una solicitud `CITADA` con `ICitaService.cancelarCita`, que aplica RN-08 de CU13 y libera la solicitud (DEC-089), y pasar después la solicitud a `CANCELADA`.
- Organizar las secuencias como en CU12: una de análisis con los tres flujos y una de diseño con «Cancelar solicitud», que es lo nuevo de CU08.
- Descargar PlantUML 1.2024.7 (la misma versión que en CU12 y CU13) para generar los PNG.

## Qué hizo la IA
- Leyó la especificación de CU08, la DEC-083, DEC-084, DEC-087, DEC-089, DEC-108 y DEC-109, los diagramas de CU06 y CU12, y las clases que se reutilizan: `ISolicitudService`, `SolicitudService`, `OperacionesSolicitudes`, `ProtocoloSolicitudes`, `FiltroSolicitudes` y `EstadoSolicitud` (CU06); `ICitaService`, `CitaService` y `Cita` (CU13); `CodigoError`; y en el cliente `PantallaSolicitudes`, `GestorSolicitudesCliente`, `FabricaServicioSolicitudes`, `ResultadoSolicitudes`, `MensajesSolicitudes` y `TareaSegundoPlano`.
- Comprobó que el cliente de CU06 ya ofrece la búsqueda con filtros y el detalle, y lo planteó como pregunta antes de diseñar.
- Generó los 5 ficheros `.puml` y sus `.png` en `docs/diagramas/CU08/`:
  - `CU08_Analisis_Clases`: frontera, control y entidades (`Solicitud`, `Cita`, `TipoPrueba` y `Recurso`) con RN-01, RN-03 a RN-05 y RN-07.
  - `CU08_Analisis_Secuencia`: consulta (6.1), detalle (6.2) y cancelación (6.3) con FA-01 a FA-08.
  - `CU08_Diseno_Clases`: paquetes `comun`, `servidor` y `cliente`, con las clases nuevas y las reutilizadas marcadas con su caso de uso.
  - `CU08_Diseno_Secuencia`: «Cancelar solicitud» desde la pantalla hasta MySQL, con FA-04 a FA-08.
  - `CU08_Mockup`: pantalla «Mis solicitudes» y diálogo de confirmación.
- Corrigió dos problemas del motor de PlantUML: en el diagrama de clases de diseño quitó una flecha entre los protocolos y pasó la nota al cuerpo de la clase, porque `smetana` fallaba; en el de clases de análisis usó el motor `dot`, porque `smetana` recortaba el título.

## Qué he revisado yo
- Que las clases e interfaces reutilizadas existen en el código con esos nombres y operaciones (`obtenerSolicitud`, `buscarSolicitudes`, `marcarCancelada`, `obtenerCita`, `cancelarCita`, `listarRecursos`, `obtenerTipoPrueba`).
- Que las clases nuevas siguen la estructura en capas de CU06 y CU12 y no modifican el código de CU06 ni de CU13.
- Que la secuencia de diseño sigue el orden acordado en la DEC-109: primero se cancela la cita y después la solicitud, y si la cita no se puede cancelar la solicitud no cambia.
- Que las clases de análisis (frontera, control y entidad) corresponden con la especificación y que las entidades son las de CU06 y CU13 (DEC-094).
- Que la secuencia de análisis cubre los flujos 6.1 a 6.3, FA-01 a FA-08 y RN-01 a RN-07.
- Que el mockup muestra los datos del apartado 8 de la especificación y no incluye la consulta de agendas (DEC-108).
