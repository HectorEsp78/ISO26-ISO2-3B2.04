# CU09 · Diagramas de análisis (issue #40)

- **Herramienta:** Claude (asistente de IA), 01/12/2026.
- **Responsable:** Carla Dacuña Fernández.

## Prompt

> Pasamos al análisis de CU09: diagrama de clases de análisis (frontera, control y entidad) y diagramas de secuencia de análisis, como pide la profesora (DEC-094).

Contexto que se le dio al asistente:

- La especificación de CU09, el análisis y diseño ya hechos para CU12 y CU13 como referencia y DEC-051 / DEC-094.

## Qué hizo la IA

- Generó en PlantUML el diagrama de clases de análisis y cinco diagramas de secuencia (crear, editar, finalizar, buscar e imagen) de CU09, con sus `.png`, en `docs/diagramas/CU09/`.

## Qué he revisado yo

- Que cada clase de análisis (frontera, control, entidad) corresponde a un elemento del caso de uso.
- Que las secuencias cubren los flujos 6.1 a 6.6 y las alternativas más importantes.
- Que los `.png` se ven bien y los enlaces de la wiki funcionan.

## Revisión por otra persona y CI

- PR #77, revisada por Óscar; check build en verde.
