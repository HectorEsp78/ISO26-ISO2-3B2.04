# CU06 · Implementación del servidor (issue #52)

- **Herramienta:** Claude (asistente de IA), 01/12/2026.
- **Responsable:** Pablo Pardo Sánchez.

## Prompt

> El modelo común de CU06 ya está; ahora vamos con el servidor y el protocolo de sockets.

Contexto que se le dio al asistente:

- Implementar el servidor de CU06 Solicitar prueba diagnóstica siguiendo el diseño aprobado
  (DEC-081 a DEC-085 y DEC-088 a DEC-090 en `DECISIONS.md`).
- Reutilizar el módulo `comun` y el servidor de CU12 para comprobar el paciente
  (`IPacienteService`) y el de CU13 para el catálogo (`ICatalogoPruebas`), con el protocolo, el
  escape y los códigos de error ya existentes (DEC-039 y DEC-057).
- El catálogo `TipoPrueba` se amplía con preparación, contraste, consentimiento y estado activo
  (DEC-082); el protocolo de CU13 no cambia.
- Las operaciones deben ser atómicas: `crearSolicitud` valida todo antes de insertar y las
  actualizaciones de estado van condicionadas al estado actual (DEC-085).
- Añadir los códigos de error de CU06 en un bloque propio de `CodigoError` y los nombres de las
  operaciones y campos en `ProtocoloSolicitudes`.
- Java 21, Maven, MySQL (H2 en las pruebas), JUnit, cobertura de ramas mínima del 75 %.

## Qué se generó

En `comun`: `ProtocoloSolicitudes`, `ValidadorSolicitud`, `ErrorCampo`, la ampliación de
`TipoPrueba` y sus pruebas. En el servidor: `ISolicitudService`, `SolicitudService`,
`ISolicitudDAO`, `SolicitudDAO`, `SolicitudException`, `ICatalogoPruebas`, `CatalogoPruebas`,
`CatalogoPruebasDAO` y `OperacionesSolicitudes`, además del registro en `Servidor`; la tabla
`solicitud` y las nuevas columnas de `tipo_prueba` en los scripts SQL; pruebas JUnit. El código se
revisó y se probó con `mvn verify`.
