# CU23 · Requisitos y análisis (uso de IA)

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable que revisa:** Carla Dacuña Fernández.

## Prompt

> Haz el análisis de CU23 a partir de la especificación y los criterios de aceptación: diagrama BCE (frontera, control, entidad) y diagrama de secuencia de análisis del flujo principal y de los alternativos relevantes, en PlantUML. Comprueba que las entidades coinciden con las de comun y que no repites las de otros casos de uso. La DEC-051 dice que no hay diagramas individuales de análisis: dime si hay que actualizarla y redáctame la DEC.

Contexto que se le dio al asistente:

- CU23 Autenticarse (RF23, It23, bloque 4, 16 h: R 2 · A 3 · D 5 · I 3 · P 3). Ficha del PUD en `docs/planificacion/` y RF23 de la wiki.
- Issues #252, #254 y #255.
- Reglas de la profesora: reutilizar el código existente, no programar de más y no adelantar iteraciones.
- Los diagramas de análisis de CU21 y CU17, y el código ya integrado en `develop`, como modelo.

## Qué generó la IA

- `docs/diagramas/CU23/`: clases de análisis (BCE) y secuencia de análisis (`.puml`).
- Comprobación de que CU23 no crea `Usuario` ni `Rol` (son de CU18) y solo añade `Credencial` y `Sesion`, que ningún otro caso de uso tiene.
- Comprobación de que la DEC-051 ya está «Sustituida por la DEC-094», aprobada: no hace falta una DEC nueva.

## Qué he revisado yo

- Que no existe todavía la ficha ampliada de CU23: los flujos alternativos FA-01 a FA-06 son provisionales y salen de RF23 y del PUD.
- Que los criterios de aceptación son los de la issue padre y que el «cerrar sesión» es un supuesto.
- Que `Usuario` y `Rol` se acuerdan con el responsable de CU18.
