# CU04 · Diagramas de análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 13/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> quiero que hagas lo mismo de requisitos, analisis diseño e implemnetacion, no las pruebas cruzadas del CU04, sino que es el que me toca a mi hacer todo menos las pruebas cruzadas

Contexto que se le dio al asistente:

- Diagramas por caso de uso según la DEC-094: análisis (clases BCE y secuencia) y diseño (clases, secuencia y mockup), en PlantUML, con el formato de CU22.
- La especificación y las decisiones DEC-137 a DEC-142, y el código ya escrito, para que los diagramas describan lo que de verdad está programado.

## Qué se generó

Seis ficheros `.puml` con su `.png` en `docs/diagramas/CU04/`: `CU04_Analisis_Clases`, `CU04_Analisis_Secuencia` (ver pruebas, incidencia y encuesta, con sus flujos alternativos), `CU04_Diseno_Clases` (`comun`, `servidor` y `cliente`), `CU04_Diseno_Secuencia_incidencia`, `CU04_Diseno_Secuencia_encuesta` y `CU04_Mockup`.

## Qué he revisado yo

Que las clases y operaciones de los diagramas existen en el código con esos nombres y que las entidades de análisis son las de CU12 (paciente) y CU10 (prueba).
