# CU22 · Especificación y decisiones (uso de IA)

- **Herramienta:** Claude (asistente de IA), 08/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> ahora quiero que como hemos hecho con el CU10, ahora lo hagas pero para el CU22, dime si necesitas saber algo de alguien, y empieza a hacer todo como en el CU10, coge toda la informacion que necesites del repositorio, y ten en cuenta que algunos casos de uso de este bloque dos ya los han terminado o los han empezado

Contexto que se le dio al asistente:

- CU22 no tiene especificación en el repositorio: solo la ficha de `Casos_de_Uso.docx` (Personal Administrativo, RF22, prioridad Media, It12, 31 h) y la frase del requisito RF22.
- Redactar la especificación con el mismo formato que la de CU10 (`docs/casos-de-uso/CU10/`) y las decisiones en `DECISIONS.md` como propuestas pendientes de aprobación (DEC-110 a DEC-116).
- Usar solo las interfaces de CU12 y CU13, que ya están en `develop`, sin modificarlas (DEC-052 y DEC-063).

## Decisiones que tomé cuando la IA preguntó

- Que la especificación la redactara la IA como la de CU10.
- Caducidad de las operaciones guardadas: 24 horas.
- El alcance (qué operaciones se pueden guardar) no lo confirmé: queda como **supuesto** en la DEC-112 y en las cuestiones abiertas, a confirmar con el equipo.

## Qué se generó

`docs/casos-de-uso/CU22/CU22_Guardar_estado_operaciones.docx` y `.pdf` (versión 0.1) y las decisiones DEC-110 a DEC-116 con su fila en el historial de `DECISIONS.md`.

## Qué he revisado yo

Que la especificación es coherente con el código (estados, caducidad, errores, formato del lote) y que los supuestos están marcados entre corchetes.
