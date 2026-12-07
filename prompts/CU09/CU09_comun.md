# CU09 · Módulo `comun`: detalle del error (issue #40)

- **Herramienta:** Claude (asistente de IA), 26/11/2026.
- **Responsable:** Carla Dacuña Fernández.

## Prompt

> Hay que hacer cambios en `comun`.

Contexto que se le dio al asistente:

- `Respuesta`, `Protocolo`, `CampoPaciente`, `CodigoError` y sus tests.

## Qué hizo la IA

- Añadió el campo `detalle` a `Respuesta`, el método `Protocolo.respuestaErrorConDetalle` y ordenó `CodigoError` por bloques.

## Qué he revisado yo

- Que los tests de CU12 y CU13 siguen pasando sin cambios.
- `mvn verify` en local con `BUILD SUCCESS`.

## Revisión por otra persona y CI

- PR #58, revisada por Álvaro; check build en verde.
