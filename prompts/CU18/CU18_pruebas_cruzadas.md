# CU18 · Pruebas cruzadas de gestionar roles y permisos

- **Herramienta:** Claude (asistente de IA), 15/12/2026.
- **Responsable:** Carla.

## Prompt

> Voy a validar el caso de uso CU18 de Óscar (DEC-052). Con su wiki de pruebas y su PR, dime qué casos ejecutar, cómo reproducirlos y cómo registrar el resultado y los fallos como issues. Hazlo según la skill que hay creada en el repositorio, que es como lo vamos a hacer todos.

Contexto que se le dio al asistente:

- La skill `Skills/pruebas-cu`, la especificación de CU18, `DECISIONS.md` y el código de CU18 de Óscar (`comun`, `servidor` y `cliente`, PR #276 y #277).
- Mi aprobación de los casos automáticos `CP-CU18-01` a `CP-CU18-63` y de los 6 manuales (`PM-CU18-01` a `PM-CU18-06`); los `CP-CU18-64` a `CP-CU18-97` los añadió la IA al escribir los tests y los he revisado.

## Qué hizo la IA

- Diseñó los casos con clases de equivalencia, valores límite y Each Use, con cada clase no válida aislada, y los contrastó con la especificación de CU18 (RN-01 a RN-11, FA y CA).
- Los escribió como tests JUnit 6 en clases nuevas `*PruebasCU18Test` de `comun`, `servidor` y `cliente`, con la base de datos H2 de prueba, servicios falsos propios y un servidor TCP de prueba. No toca el código de producción ni los tests de Óscar.
- Dejó escritos como pruebas los comportamientos que la especificación pide y que el código no cumple, para que fallen y se puedan registrar como defectos, en lugar de adaptarlas al código.

## Qué he revisado yo

- Que los casos cubren los criterios de aceptación de CU18 y que cada test lleva su identificador `CP-CU18-nn`.
- Que `mvn verify` y el informe de Surefire coinciden con lo que se anota en la wiki.

## Revisión por otra persona y CI

- PR pendiente de revisión por Óscar; check build pendiente.
