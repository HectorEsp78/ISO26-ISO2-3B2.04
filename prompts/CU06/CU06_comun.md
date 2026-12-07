# CU06 · Modelo compartido y códigos de error (issue #51)

- **Herramienta:** Claude (asistente de IA), 29/11/2026.
- **Responsable:** Pablo Pardo Sánchez.

## Prompt

> Empezamos CU06 por el módulo común: deja preparado el modelo de la solicitud para que lo usen el cliente y el servidor.

Contexto que se le dio al asistente:

- Implementar la parte del módulo `comun` de CU06 Solicitar prueba diagnóstica siguiendo la
  especificación (apartado 8) y las decisiones DEC-081 y DEC-084 de `DECISIONS.md`.
- Seguir el criterio de CU12, CU13, CU09 y CU10: las entidades van en
  `es.uclm.esi.iso2.comun.dominio` y las usan igual el cliente y el servidor (DEC-058 y DEC-055).
- Antes de validar se eliminan los espacios del principio y del final de los textos.
- Añadir los códigos de error de CU06 en un bloque propio de `CodigoError` (`// --- CU06 ---`).
- Java 21, Maven, JUnit, cobertura de ramas mínima del 75 %.

## Qué se generó

`Solicitud`, `DatosSolicitud`, `FiltroSolicitudes`, `EstadoSolicitud`, `Prioridad` y las constantes
de error de CU06 en `CodigoError`, junto con sus pruebas JUnit. Al implementar el servidor se
completó el módulo con `ValidadorSolicitud`, `ErrorCampo`, `ProtocoloSolicitudes` y la ampliación
de `TipoPrueba` (DEC-082 y DEC-084). El código se revisó y se probó con `mvn verify`.
