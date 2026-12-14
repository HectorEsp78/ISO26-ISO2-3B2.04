# CU17 · Pruebas cruzadas de configurar parámetros del sistema

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable:** Álvaro.

## Prompt

> Haz las pruebas cruzadas del CU17 de Alberto (DEC-052, reparto del Acta 8) con la skill `pruebas-cu` del repositorio: primero los pasos 1 y 2 para que los apruebe, y después los tests, `mvn verify` y el informe para la wiki.

Contexto que se le dio al asistente:

- La skill `Skills/pruebas-cu`, la especificación de CU17, `DECISIONS.md` (DEC-147 a DEC-152) y el código de CU17 de Alberto (`comun`, `servidor` y `cliente`, PR #244 y #246).
- Mi aprobación de los 79 casos automáticos (`CP-CU17-01` a `CP-CU17-79`) y de los 4 manuales (`PM-CU17-01` a `PM-CU17-04`).

## Qué hizo la IA

- Diseñó los casos con clases de equivalencia, valores límite y Each Use, con cada clase no válida aislada.
- Los escribió como tests JUnit 6 en 5 clases nuevas `*PruebasCU17Test` de `servidor` y `cliente`, usando la base de datos H2 de prueba de Alberto (`BaseDatosConfiguracion`), el `CatalogoPruebasDAO` de CU06 para comprobar que un tipo desactivado deja de ofrecerse, servicios falsos propios y un servidor TCP de prueba. No toca el código de producción ni los tests de Alberto.
- No encontró defectos: los 103 tests (79 casos) pasan.

## Qué he revisado yo

- Que los casos cubren los criterios de aceptación de CU17 y que cada test lleva su identificador `CP-CU17-nn`.
- Que `mvn verify` y el informe de Surefire coinciden con lo que se anota en la wiki.

## Revisión por otra persona y CI

- PR pendiente de revisión por Alberto; check build pendiente.
