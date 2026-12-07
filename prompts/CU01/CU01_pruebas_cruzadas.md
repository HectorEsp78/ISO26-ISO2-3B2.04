# CU01 · Pruebas cruzadas de las citas del paciente (issue #125)

- **Herramienta:** Claude (asistente de IA), 07/12/2026.
- **Responsable:** Carla Dacuña Fernández.

## Prompt

> Voy a validar el caso de uso CU01 de Óscar (DEC-052). Con su wiki de pruebas y su PR, dime qué casos ejecutar, cómo reproducirlos y cómo registrar el resultado y los fallos como issues. Hazlo según la skill que hay creada en el repositorio, que es como lo vamos a hacer todos.

Contexto que se le dio al asistente:

- La skill `Skills/pruebas-cu`, la especificación de CU01, `DECISIONS.md` y el código de CU01 de Óscar (servidor, comunes y cliente).
- Mi aprobación de los 98 casos automáticos (`CP-CU01-01` a `CP-CU01-98`) y de los 4 manuales (`PM-CU01-01` a `PM-CU01-04`), y la sub-issue #125.

## Qué hizo la IA

- Diseñó los casos con partición en clases de equivalencia, valores límite y cada uso, y los escribió como tests JUnit en las clases `*PruebasCU01Test` de `comun`, `servidor` y `cliente`, sin tocar el código de producción.

## Qué he revisado yo

- Que los casos cubren los criterios de aceptación de CU01 y que cada test lleva su identificador `CP-CU01-nn`.
- Que `mvn verify` y el informe de Surefire coinciden con lo que se anota en la wiki.
- Que cada fallo está abierto como issue con resultado esperado y obtenido.

## Revisión por otra persona y CI

- PR pendiente de revisión por Óscar; check build pendiente.
