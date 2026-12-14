# CU21 · Requisitos y análisis (uso de IA)

- **Herramienta:** Claude (asistente de IA), 13/12/2026.
- **Responsable que revisa:** Carla Dacuña Fernández.

## Prompt

> Haz el análisis de CU21 a partir de la especificación y los criterios de aceptación: diagrama BCE (frontera, control, entidad) y diagrama de secuencia de análisis del flujo principal y de los alternativos relevantes, en PlantUML. Comprueba que las entidades coinciden con las de comun y que no repites las de otros casos de uso. La DEC-051 dice que no hay diagramas individuales de análisis: dime si hay que actualizarla y redáctame la DEC.

Contexto que se le dio al asistente:

- CU21 Generar estadísticas globales (RF21, It18, bloque 3, 28 h: R 2 · A 5 · D 8 · I 8 · P 5). Ficha de `docs/planificacion/Casos_de_Uso.pdf` y detalle de la iteración en `Nueva_Planificacion_PUD.pdf`.
- Issues #197 (padre), #198 (servidor) y #199 (cliente).
- Reglas de la profesora: reutilizar el código existente, no programar de más y no adelantar iteraciones.
- La ficha y los diagramas de CU11 y CU16, y el código de `estadisticas` ya integrado en `develop`, como modelo.

## Qué generó la IA

- Ficha ampliada `docs/casos-de-uso/CU21/` (docx y pdf): flujos 6.1 a 6.4, FA-01 a FA-07, RN-01 a RN-08, CA-01 a CA-13.
- `docs/diagramas/CU21/`: clases de análisis (BCE) y secuencia de análisis (`.puml` y `.png`).
- Comprobación de que las entidades (`Solicitud`, `Cita`, `Prueba`, `TipoPrueba` y `Recurso`) son las de `comun` y de otros casos de uso, y que el análisis no crea ninguna nueva.
- Aviso de que la DEC-051 sigue como «Aprobada» aunque la DEC-094 la sustituye, y el cambio de su estado a «Sustituida por la DEC-094». No hace falta una DEC nueva.

## Qué he revisado yo

- Que el alcance de CU21 es el de RF21 y que no repite los informes de CU16: son las tres estadísticas de CU11 sin limitarse a un médico, más el uso por médico.
- Que las reglas de cálculo son las de CU11 y que los totales globales coinciden con la suma de los de cada médico (CA-07).
- Que no salen datos de los pacientes y que el rol de administrador es provisional hasta CU23.
- Que los diagramas son coherentes con la ficha.
