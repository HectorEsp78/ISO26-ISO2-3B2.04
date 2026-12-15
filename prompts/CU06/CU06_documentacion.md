# CU06 · Documentación del caso de uso (uso de IA)

## Objetivo
Redactar la especificación de CU06 «Solicitar prueba diagnóstica» en
`docs/casos-de-uso/CU06/CU06_Solicitar_prueba_diagnostica.docx` (y su `.pdf`).

## Prompt de partida (resumen)
> Redacta la especificación de CU06 con la plantilla de los demás casos de uso: actores,
> precondiciones, flujo principal, flujos alternativos y de excepción, reglas de negocio RN-xx y
> criterios de aceptación CA-xx. Apóyate en el modelo compartido que ya existe en `comun`
> (`Solicitud`, `DatosSolicitud`, `FiltroSolicitudes`, `EstadoSolicitud`, `Prioridad`) y en
> `DECISIONS.md`; marca [supuesto] donde no haya información.

## Qué se generó
- La especificación de CU06 con sus flujos, reglas y criterios de aceptación, que después alimentó
  el modelo de `comun` (`ValidadorSolicitud`, `ErrorCampo`, `ProtocoloSolicitudes`) y los casos de
  prueba `CP-CU06-nn`.

## Qué he revisado yo
- Que los estados de la solicitud y las validaciones de la especificación coinciden con
  `EstadoSolicitud` y `ValidadorSolicitud`, y que cada regla se traza a un caso de prueba.
