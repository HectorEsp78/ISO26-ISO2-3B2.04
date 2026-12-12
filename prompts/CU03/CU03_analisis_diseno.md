# CU03 · Requisitos, análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 07/12/2026.
- **Responsable que revisa:** Álvaro Braojos Martín.

## Prompt

> Vale, vamos a hacer mi issue que me toca ahora como hicimos con el otro.

Contexto que se le dio al asistente (el mismo proceso que CU13):

- CU03 Consultar historial de pruebas (RF03, It8, bloque 2, 8 h). Ficha de `docs/planificacion/Casos_de_Uso.pdf`.
- Criterio de la profesora: ficha ampliada; clases de análisis (frontera, control, entidad) y secuencia de análisis por CU (DEC-094); en diseño, clases con interfaces y DTO, secuencia y mockup. PlantUML.
- Usa CU10 (pruebas) y CU09 (informes), pero sus búsquedas van por médico: hace falta una consulta propia por DNI del paciente. Sin CU23, el paciente se identifica por DNI y hay que proponerlo como decisión.

## Qué generó la IA

- Ficha ampliada `docs/casos-de-uso/CU03/` (docx y pdf): flujos 6.1 y 6.2, FA-01 a FA-07, RN-01 a RN-05, CA-01 a CA-08.
- `docs/diagramas/CU03/`: clases y secuencia de análisis, clases y secuencia de diseño y mockup (`.puml` y `.png`).
- Propuestas DEC-099 a DEC-102 en `DECISIONS.md`.

## Qué he revisado yo

- Que la ficha cuenta lo que pide RF03 y que las reglas (solo pruebas realizadas, solo informes finalizados) tienen sentido para un paciente.
- Que las entidades del análisis son las de CU12, CU10, CU06 y CU09 y que CU03 no crea ninguna.
- Que las clases, métodos y operaciones del diseño son las del código que se sube.
- Que el mockup coincide con la pantalla JavaFX.
