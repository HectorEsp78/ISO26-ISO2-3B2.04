# CU11 · Requisitos, análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 12/12/2026.
- **Responsable que revisa:** Álvaro Braojos Martín.

## Prompt

> Supuestamente han hecho la segunda release y podemos hacer ya mi nuevo caso de uso. Dime si es verdad y, si puedo, vamos a hacerlo como los demás.

Contexto que se le dio al asistente (el mismo proceso que CU13 y CU03):

- CU11 Consultar estadísticas (RF11, It16, bloque 3, 26 h: R 2 · A 4 · D 6 · I 10 · P 4). Ficha de `docs/planificacion/Casos_de_Uso.pdf` y detalle de la iteración en `Nueva_Planificacion_PUD.pdf`.
- Criterio de la profesora: ficha ampliada; clases y secuencia de análisis por CU (DEC-094); en diseño, clases con interfaces y DTO, secuencia y mockup. PlantUML.
- Usa las solicitudes de CU06, las citas de CU13 y las pruebas de CU10. CU07 (seguimientos) todavía no está en `develop`. Seguir el patrón de CU16, que tiene informes parecidos.

## Qué generó la IA

- Ficha ampliada `docs/casos-de-uso/CU11/` (docx y pdf): flujos 6.1 a 6.3, FA-01 a FA-07, RN-01 a RN-06, CA-01 a CA-10.
- `docs/diagramas/CU11/`: clases y secuencia de análisis, clases y secuencia de diseño y mockup (`.puml` y `.png`).
- `docs/diseno/CU11/CU11_Diseno.md`: capas, consulta, trazabilidad y casos de prueba.
- Propuestas DEC-129 a DEC-132 en `DECISIONS.md`.

## Qué he revisado yo

- Que la ficha cuenta lo que pide RF11 y que la definición de adherencia (realizadas entre realizadas y canceladas) tiene sentido mientras no esté CU07.
- Que el médico solo ve sus solicitudes y que no salen datos de los pacientes.
- Que las clases, métodos y operaciones del diseño son las del código que se sube.
- Que el mockup coincide con la pantalla JavaFX.
