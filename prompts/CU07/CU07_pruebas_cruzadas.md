# CU07 · Pruebas cruzadas de la prescripción de pruebas de seguimiento

- **Herramienta:** Claude (asistente de IA), 13/12/2026.
- **Responsable:** Carla Dacuña Fernández.

## Prompt

> Voy a validar el caso de uso CU07 de Óscar (DEC-052). Con su wiki de pruebas y su PR, dime qué casos ejecutar, cómo reproducirlos y cómo registrar el resultado y los fallos como issues. Hazlo según la skill que hay creada en el repositorio, que es como lo vamos a hacer todos.

Contexto que se le dio al asistente:

- La skill `Skills/pruebas-cu`, la especificación de CU07, `DECISIONS.md` y el código de CU07 de Óscar (servidor, comunes y cliente).
- Mi aprobación de los casos de diseño (`CP-CU07-01` a `CP-CU07-133`) y de un caso añadido (`CP-CU07-134`) a partir del apartado «En caso de fallo» de la especificación.

## Qué hizo la IA

- Diseñó los casos con partición en clases de equivalencia, valores límite y cada uso, y los escribió como tests JUnit en 11 clases `*PruebasCU07Test` de `comun`, `servidor` y `cliente`, sin tocar el código de producción.

## Qué he revisado yo

- Que los casos cubren los flujos, las reglas de negocio y los flujos alternativos de CU07 y que cada test lleva su identificador `CP-CU07-nn`.
- Que `mvn verify` y los informes de Surefire y JaCoCo coinciden con lo que se anota en la wiki.
- Que cada defecto está abierto como issue con resultado esperado y obtenido.

## Revisión por otra persona y CI

- PR pendiente de revisión por Óscar; check build pendiente.
