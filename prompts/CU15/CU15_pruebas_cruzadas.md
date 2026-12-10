# CU15 · Pruebas cruzadas de las listas de espera (issue #156)

- **Herramienta:** Claude (asistente de IA), 10/12/2026.
- **Responsable:** Carla Dacuña Fernández.

## Prompt

> Voy a validar el caso de uso CU15 de Óscar (DEC-052). Con su wiki de pruebas y su PR, dime qué casos ejecutar, cómo reproducirlos y cómo registrar el resultado y los fallos como issues. Hazlo según la skill que hay creada en el repositorio, que es como lo vamos a hacer todos.

Contexto que se le dio al asistente:

- La skill `Skills/pruebas-cu`, la especificación de CU15, `DECISIONS.md` y el código de CU15 de Óscar (servidor, comunes y cliente).
- Mi aprobación de los 49 casos de diseño (`CP-CU15-01` a `CP-CU15-49`) y la sub-issue #156.

## Qué hizo la IA

- Diseñó los casos con partición en clases de equivalencia, valores límite y cada uso, y los escribió como tests JUnit en 11 clases `*PruebasCU15Test` de `comun`, `servidor` y `cliente` (169 tests), sin tocar el código de producción salvo el arreglo del defecto `DEF-CU15-01` (#157), en un commit aparte.

## Qué he revisado yo

- Que los casos cubren los flujos, las reglas de negocio y los flujos alternativos de CU15 y que cada test lleva su identificador `CP-CU15-nn`.
- Que `mvn verify` y los informes de Surefire y JaCoCo coinciden con lo que se anota en la wiki.
- Que el defecto está abierto como issue con resultado esperado y obtenido.

## Revisión por otra persona y CI

- PR pendiente de revisión por Óscar; check build pendiente.
