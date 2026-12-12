# CU22 · Diagramas de análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 08/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> ahora quiero que como hemos hecho con el CU10, ahora lo hagas pero para el CU22 […] empieza a hacer todo como en el CU10

Contexto que se le dio al asistente:

- Diagramas por caso de uso según la DEC-094: análisis (clases BCE y secuencia) y diseño (clases, secuencia y mockup), en PlantUML, con el formato de CU10 y CU02.
- La especificación y las decisiones DEC-110 a DEC-116, y el código ya escrito, para que los diagramas describan lo que de verdad está programado.

## Qué se generó

Seis ficheros `.puml` con su `.png` en `docs/diagramas/CU22/`: `CU22_Analisis_Clases`, `CU22_Analisis_Secuencia` (guardar, continuar, confirmar y descartar, con sus flujos alternativos), `CU22_Diseno_Clases` (`comun`, `servidor` y `cliente`), `CU22_Diseno_Secuencia_guardar`, `CU22_Diseno_Secuencia_confirmar` (lote de citas, con la compensación) y `CU22_Mockup`.

## Qué he revisado yo

Que las clases y operaciones de los diagramas existen en el código con esos nombres y que las entidades de análisis son las de CU12 y CU13.
