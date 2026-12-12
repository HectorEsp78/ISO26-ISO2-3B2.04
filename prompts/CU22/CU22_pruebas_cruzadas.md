# CU22 · Pruebas cruzadas de guardar el estado de operaciones en curso

- **Herramienta:** Claude (asistente de IA), 10/12/2026.
- **Responsable:** Álvaro.

## Prompt

> Haz las pruebas cruzadas del CU22 de Alberto (DEC-052, reparto del Acta 8) con la skill `pruebas-cu` del repositorio: primero los pasos 1 y 2 para que los apruebe, y después los tests, `mvn verify` y el informe para la wiki.

Contexto que se le dio al asistente:

- La skill `Skills/pruebas-cu`, la especificación de CU22, `DECISIONS.md` (DEC-110 a DEC-116) y el código de CU22 de Alberto (`comun`, `servidor` y `cliente`).
- Mi aprobación de los 80 casos automáticos (`CP-CU22-101` a `CP-CU22-180`: 27 válidos y 53 no válidos) y de los 3 manuales (`PM-CU22-01` a `PM-CU22-03`). Empiezan en el 101 porque Alberto ya usa `CP-CU22-01` a `CP-CU22-66` en sus tests.

## Qué hizo la IA

- Diseñó los casos con clases de equivalencia, valores límite y Each Use, con cada clase no válida aislada.
- Los escribió como tests JUnit 6 en 9 clases nuevas `*PruebasCU22Test` de `comun`, `servidor` y `cliente`, con dobles propios (ejecutores falsos, CU12 y CU13 simulados, DAO en memoria, servidor TCP de prueba) y relojes ajustables. No toca el código de producción ni los tests de Alberto.
- No encontró defectos: los 80 casos pasan.

## Qué he revisado yo

- Que los casos cubren los criterios de aceptación de CU22 y que cada test lleva su identificador `CP-CU22-nnn`.
- Que `mvn verify` y el informe de Surefire coinciden con lo que se anota en la wiki.

## Revisión por otra persona y CI

- PR pendiente de revisión por Alberto; check build pendiente.
