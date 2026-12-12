# CU03 · Pruebas cruzadas del historial de pruebas del paciente (issue #153)

- **Herramienta:** Claude (asistente de IA), 10/12/2026.
- **Responsable:** Alberto.

## Prompt

> Quiero hacer mi bloque 2 con las pruebas cruzadas del CU03 de Álvaro (DEC-052), como ya hicimos con los otros casos de uso, usando la skill `pruebas-cu` del repositorio.

Contexto que se le dio al asistente:

- La skill `Skills/pruebas-cu`, la especificación de CU03, `DECISIONS.md` (DEC-099 a DEC-102) y el código de CU03 de Álvaro (comunes, servidor y cliente).
- Mi aprobación de los 112 casos automáticos (`CP-CU03-01` a `CP-CU03-112`: 38 válidos y 74 no válidos).

## Qué hizo la IA

- Diseñó los casos con partición en clases de equivalencia, valores límite y cada uso, y los escribió como tests JUnit en las clases `*PruebasCU03Test` de `comun`, `servidor` y `cliente`, sin tocar el código de producción.
- Detectó una no conformidad (NC-CU03-01): con un DNI no registrado o de baja y un rango de fechas invertido, `HistorialService` responde `PACIENTE_NO_ENCONTRADO` / `PACIENTE_DE_BAJA` en lugar de `CAMPO_NO_VALIDO` en `hasta`, que es lo que pide el flujo de la especificación (la validación va antes que la comprobación del paciente). Los casos `CP-CU03-65` y `CP-CU03-66` quedan con `@Disabled` y el motivo, para no romper el build; no se ha corregido el código de Álvaro.

## Qué he revisado yo

- Que los casos cubren los criterios de aceptación de CU03 y que cada test lleva su identificador `CP-CU03-nn`.
- Que `mvn verify` y el informe de Surefire coinciden con lo que se anota en la wiki.
- Que el fallo está abierto como issue con resultado esperado y obtenido.

## Revisión por otra persona y CI

- PR pendiente de revisión por Álvaro; check build pendiente.
