# CU04 · Pruebas cruzadas de registrar incidencias y encuestas

- **Herramienta:** Claude (asistente de IA), 13/12/2026.
- **Responsable:** Álvaro.

## Prompt

> Haz las pruebas cruzadas del CU04 de Alberto (DEC-052, reparto del Acta 8) con la skill `pruebas-cu` del repositorio: primero los pasos 1 y 2 para que los apruebe, y después los tests, `mvn verify` y el informe para la wiki.

Contexto que se le dio al asistente:

- La skill `Skills/pruebas-cu`, la especificación de CU04, `DECISIONS.md` (DEC-137 a DEC-142 y DEC-102) y el código de CU04 de Alberto (`comun`, `servidor` y `cliente`, PR #209, #210, #211 y #213).
- Mi aprobación de los 59 casos automáticos (`CP-CU04-01` a `CP-CU04-59`) y de los 3 manuales (`PM-CU04-01` a `PM-CU04-03`).

## Qué hizo la IA

- Diseñó los casos con clases de equivalencia, valores límite y Each Use, con cada clase no válida aislada.
- Los escribió como tests JUnit 6 en 5 clases nuevas `*PruebasCU04Test` de `servidor` y `cliente`, usando la base de datos H2 de prueba de Alberto (`BaseDatosOpinion`), el servidor real por sockets, servicios falsos propios y un servidor TCP de prueba. No toca el código de producción ni los tests de Alberto.
- No encontró defectos: los 63 tests (59 casos) pasan.

## Qué he revisado yo

- Que los casos cubren los criterios de aceptación de CU04 y que cada test lleva su identificador `CP-CU04-nn`.
- Que `mvn verify` y el informe de Surefire coinciden con lo que se anota en la wiki.

## Revisión por otra persona y CI

- PR pendiente de revisión por Alberto; check build pendiente.
