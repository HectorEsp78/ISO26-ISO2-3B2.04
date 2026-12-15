# CU05 · Documentación del caso de uso (uso de IA)

## Objetivo
Redactar la especificación de CU05 «Consultar pruebas de seguimiento» en
`docs/casos-de-uso/CU05/CU05_Consultar_pruebas_de_seguimiento.docx` (y su `.pdf`).

## Prompt de partida (resumen)
> Redacta la especificación de CU05 con la plantilla de los demás casos de uso: actores,
> precondiciones, flujo principal, flujos alternativos y de excepción, reglas de negocio RN-xx y
> criterios de aceptación CA-xx. Basate en lo que ya hace el código y marca [supuesto] donde no haya
> información; no inventes reglas que no estén en el código o en `DECISIONS.md`.

## Qué se generó
- La especificación de CU05 con sus flujos, reglas de negocio y criterios de aceptación, que después
  alimentó el diseño (`docs/diseno/CU05/CU05_Diseno.md`) y los casos de prueba `CP-CU05-nn`.

## Qué he revisado yo
- Que los flujos alternativos coinciden con los errores que devuelve el protocolo y que cada regla
  RN-xx se puede trazar a un caso de prueba.
