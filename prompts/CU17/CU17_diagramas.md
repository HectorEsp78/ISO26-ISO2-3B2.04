# CU17 · Diagramas de análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> Ahora quiero hacer el caso de uso con sus requisitos, analisis, diseño e implementacion como los otros para el CU17, coge toda la informacion que necesites o preguntamela a mi, ya he creado los issues, solo tienes que darme la descripcion de cada uno y es el #236, #237 y 238 respectivamente

Contexto que se le dio al asistente:

- Diagramas por caso de uso según la DEC-094: análisis (clases BCE y secuencia) y diseño (clases, secuencia y mockup), en PlantUML, con el formato de CU04 y CU22.
- La especificación y las decisiones DEC-147 a DEC-152, y el código ya escrito, para que los diagramas describan lo que de verdad está programado.

## Qué se generó

Siete ficheros `.puml` con su `.png` en `docs/diagramas/CU17/`: `CU17_Analisis_Clases`, `CU17_Analisis_Secuencia` (tipos de prueba y horario, con sus flujos alternativos), `CU17_Diseno_Clases` (`comun`, `servidor` y `cliente`), `CU17_Diseno_Secuencia_tipo` (crear un tipo de prueba), `CU17_Diseno_Secuencia_horario` (guardar el horario de un día) y dos mockups, `CU17_Mockup` (tipos de prueba) y `CU17_Mockup_horario`.

## Qué he revisado yo

Que las clases y operaciones de los diagramas existen en el código con esos nombres y que las entidades de análisis son `tipo_prueba` (ya existente, de CU06) y la tabla nueva del horario.
