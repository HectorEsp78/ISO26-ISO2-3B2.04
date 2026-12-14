# CU17 · Especificación y decisiones (uso de IA)

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> Ahora quiero hacer el caso de uso con sus requisitos, analisis, diseño e implementacion como los otros para el CU17, coge toda la informacion que necesites o preguntamela a mi, ya he creado los issues, solo tienes que darme la descripcion de cada uno y es el #236, #237 y 238 respectivamente

Contexto que se le dio al asistente:

- Fuentes del repositorio: el enunciado de RF17 (`Especificacion_de_Requisitos.pdf`), la ficha de CU17 en `Casos_de_Uso.pdf` (administrador, prioridad Baja, It19) y la `Nueva_Planificacion_PUD.pdf` (32 h; unos cinco parámetros a unas dos horas cada uno; «es la base de otros CU»).
- Formato de la especificación de CU22 y CU04, y decisiones en `DECISIONS.md` como propuestas pendientes de aprobación (DEC-147 a DEC-152).
- Dejar fuera el cambio de código de otros casos de uso (DEC-052).

## Decisiones que tomé cuando la IA preguntó

- Que CU17 configura dos grupos de parámetros: los tipos de prueba con su protocolo y el horario general del centro. El resto de RF17 (antelaciones de avisos, plazos por prioridad y otras políticas de citación) queda fuera y anotado como cuestión abierta.
- Que CU17 solo guarda y sirve los datos, sin cambiar el código ni las pruebas de ningún otro caso de uso.

## Qué se generó

`docs/casos-de-uso/CU17/CU17_Configurar_parametros_del_sistema.docx` y `.pdf` (versión 0.1) y las decisiones DEC-147 a DEC-152 con su fila en el historial de `DECISIONS.md`.

## Qué he revisado yo

Que la especificación es coherente con el código (límites de nombre, duración y preparación, máximo de tramos, errores y orden de validación) y que los supuestos están marcados entre corchetes.
