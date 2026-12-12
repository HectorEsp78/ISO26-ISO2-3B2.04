# CU02 · Diseño y escritura de pruebas (uso de IA)

- **Herramienta:** Claude (asistente de IA), 07/12/2026.
- **Responsable:** Carla Dacuña Fernández (pruebas unitarias). Las pruebas cruzadas las hará otra persona, pendiente de asignar.

## Prompts

> Diseña las pruebas de CU02 siguiendo los 4 pasos de la wiki: 1) valores de prueba por parámetro (válidos, inválidos, límites), 2) combinación con each-choice o pairwise (elige y justifica cuál, no hagas todas las combinaciones), 3) tabla de casos con identificador, entradas y resultado esperado, y 4) formato de informe de pruebas. Dame el texto completo de la página de la wiki y de la issue. Cada caso debe poder trazarse a un criterio de aceptación.

> Escribe los tests de [CU02] a partir de la tabla de casos de la wiki: cada test lleva el identificador de su caso en @DisplayName. Dime qué caso queda sin test y qué cobertura de ramas debe dar JaCoCo (≥75 %). Si no puedes ejecutar los tests, dilo claramente y dime qué debo mirar en mvn verify. Después, redacta el informe de pruebas de la wiki con los resultados que yo te pase.

## Qué se generó

- Diseño de casos con clases de equivalencia, valores límite y Each Use con aislamiento de inválidas (no se usa pairwise: las variables casi no interactúan), con trazabilidad a CA-01 a CA-11.
- Tests JUnit en `comun`, `servidor` y `cliente`, con el identificador `CP-CU02-nn` en cada `@DisplayName`.
- Borrador del informe de la wiki, que se completa con los resultados reales de `mvn verify`.

## Qué he revisado yo

- Que cada caso de la tabla tiene su test y que los resultados esperados coinciden con la ficha del caso de uso.
- Los números de Surefire y JaCoCo que van al informe, tomados de `mvn verify` en local.
