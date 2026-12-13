# CU04 · Especificación y decisiones (uso de IA)

- **Herramienta:** Claude (asistente de IA), 13/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> quiero que hagas lo mismo de requisitos, analisis diseño e implemnetacion, no las pruebas cruzadas del CU04, sino que es el que me toca a mi hacer todo menos las pruebas cruzadas

Contexto que se le dio al asistente:

- CU04 no tiene especificación en el repositorio. Fuente indicada: el enunciado de RF04 («El sistema permitirá al paciente: Registrar incidencias relacionadas con el servicio y cumplimentar encuestas de satisfacción sobre la atención recibida y las pruebas realizadas») y los demás casos de uso del repositorio.
- Redactar la especificación con el mismo formato que la de CU22 y las decisiones en `DECISIONS.md` como propuestas pendientes de aprobación (DEC-137 a DEC-142).
- Usar solo la comprobación de pacientes de CU12 y leer las pruebas de CU10 como hace CU03, sin modificar el código de otros casos de uso (DEC-052 y DEC-063).

## Decisiones que tomé cuando la IA preguntó

- Que el CU04 es «Registrar incidencias y encuestas» (paciente).
- Que la información sale del enunciado y del repositorio.
- La prioridad, la iteración y las horas de CU04 no están en el repositorio: quedan como **supuesto** en la ficha y en las cuestiones abiertas, a confirmar con el equipo.

## Qué se generó

`docs/casos-de-uso/CU04/CU04_Registrar_incidencias_y_encuestas.docx` y `.pdf` (versión 0.1) y las decisiones DEC-137 a DEC-142 con su fila en el historial de `DECISIONS.md`.

## Qué he revisado yo

Que la especificación es coherente con el código (categorías, límites de 500 caracteres, valoraciones de 1 a 5, errores y orden de validación) y que los supuestos están marcados entre corchetes.
