# CU14 · Documentación del caso de uso (uso de IA)

## Objetivo
Redactar la especificación de CU14 «Administrar agendas» en
`docs/casos-de-uso/CU14/CU14_Administrar_agendas.docx` (y su `.pdf`).

## Prompt de partida (resumen)
> Redacta la especificación de CU14 con la plantilla de los demás casos de uso: actores,
> precondiciones, flujo principal (crear agenda, añadir franjas, bloquear/desbloquear, cerrar o
> eliminar), consulta de disponibilidad del médico, flujos alternativos y de excepción, reglas de
> negocio RN-xx y criterios de aceptación CA-xx. Ten en cuenta DEC-117 (integración blanda con
> CU13) y marca [supuesto] donde no haya información.

## Qué se generó
- La especificación de CU14 con sus flujos, reglas y criterios de aceptación, que después alimentó
  los diagramas de `docs/diagramas/CU14/` y los casos de prueba `CP-CU14-nn`.

## Qué he revisado yo
- Que los estados de la agenda (`CERRADA`) y las reglas de borrado coinciden con el código, y que
  cada regla se traza a un caso de prueba.
