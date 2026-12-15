# CU05 · Diseño · Prompt y resultado

## Objetivo
Redactar el diseño de CU05 «Consultar pruebas de seguimiento» a partir de la especificación y de
los diagramas de análisis, con el formato de los CU ya diseñados.

## Prompt de partida (resumen)
> Con la especificación de CU05 (`docs/casos-de-uso/CU05/`) y los diagramas de análisis en
> `docs/diagramas/CU05/`, escribe `docs/diseno/CU05/CU05_Diseno.md`: arquitectura en capas, clases
> de cada módulo, protocolo, decisiones nuevas y trazabilidad con las reglas RN-xx y los casos de
> prueba CP-CU05-nn. Marca [supuesto] donde la especificación no diga nada y no nombres clases que
> no estén en los diagramas o en el código.

## Qué se generó
- `docs/diseno/CU05/CU05_Diseno.md` con la arquitectura por capas, el modelo de seguimiento,
  `ProtocoloConsultaSeguimientos`, los servicios de servidor y cliente y la tabla de casos de prueba.
- Las decisiones nuevas de CU05 en `DECISIONS.md`, referenciadas desde el diseño (entre ellas
  `DEC-146`, aplicada en el cliente).

## Qué he revisado yo
- Que las clases nombradas existen en el código o en los diagramas, que el protocolo respeta el
  formato general de `Protocolo` y que los [supuesto] están marcados.
