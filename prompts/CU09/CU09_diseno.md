# CU09 · Diseño: decisiones y diagramas (issue #40)

- **Herramienta:** Claude (asistente de IA), 26/11/2026 (decisiones) y 01/12/2026 (diagramas).
- **Responsable:** Carla Dacuña Fernández.

## Prompt

> Vamos a hacer el diseño con los cambios que hemos hecho.

Contexto que se le dio al asistente:

- Estructura de CU12 y CU13, DEC-055 a DEC-067 y el repositorio del equipo.
- Para los diagramas: el servidor de CU09 ya integrado en `develop` y la interfaz `IConsultaPruebas` de CU10 (DEC-075).

## Qué hizo la IA

- Propuso DEC-068 a DEC-073 (modelo de informe e imagen, interfaces, protocolo, almacenamiento de imágenes, tablas SQL y estructura del cliente).
- Generó el diagrama de clases de diseño, tres secuencias de diseño (crear, finalizar e imagen), tres mockups y `docs/diseno/CU09/CU09_Diseno.md` (capas, SOLID, reutilización y trazabilidad).

## Qué he revisado yo

- Que las clases, interfaces y métodos del diagrama existen en el código con esos nombres.
- Que el diseño respeta las capas y los principios SOLID, y que reutiliza CU12, CU13 y CU10 en lugar de duplicar.
- Que los diagramas se exportan sin errores de PlantUML.

## Revisión por otra persona y CI

- Decisiones: PR #56, revisada por Alberto. Diagramas y documento de diseño: PR #82, revisada por Óscar; check `build` en verde.
