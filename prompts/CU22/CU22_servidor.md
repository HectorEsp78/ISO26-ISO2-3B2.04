# CU22 · Implementación del servidor

- **Herramienta:** Claude (asistente de IA), 08/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> ahora quiero que como hemos hecho con el CU10, ahora lo hagas pero para el CU22 […] empieza a hacer todo como en el CU10, coge toda la informacion que necesites del repositorio

Contexto que se le dio al asistente:

- Implementar CU22 Guardar estado de operaciones en curso siguiendo el diseño de las DEC-110 a DEC-116, con la estructura de CU02 y CU10: servicio con interfaz, DAO JDBC, excepción con código y detalle, y operaciones de sockets.
- Partir de `develop` y usar solo `IPacienteService` (CU12) e `ICitaService` (CU13) para confirmar las operaciones, sin modificarlos.
- Confirmar un lote de citas debe ser todo o nada; CU13 solo reprograma de una en una, así que se compensa devolviendo las ya cambiadas (DEC-113).
- Java 21, Maven, MySQL (H2 en las pruebas), JUnit, cobertura de ramas mínima del 75 %.
- Añadir los códigos de error de CU22 en un bloque propio de `CodigoError`.

## Qué se generó

Modelo (`OperacionEnCurso`, `ResumenOperacion`, `TipoOperacion`, `EstadoOperacion`, `CampoOperacion`), `ValidadorOperacionEnCurso`, `ProtocoloOperaciones` y los tres códigos de error en `comun`; `IOperacionEnCursoService`, `OperacionEnCursoService`, `IOperacionEnCursoDAO`, `OperacionEnCursoDAO`, `OperacionEnCursoException`, `EjecutorOperacion` con sus tres ejecutores y `OperacionesEnCurso` en el servidor; la tabla `operacion_en_curso` en el script SQL y su conexión en `Servidor.crear`; pruebas JUnit (servicio con DAO en memoria, ejecutores con CU12 y CU13 simulados, protocolo y DAO con H2).

## Qué he revisado yo

Que el código no modifica clases de CU12 ni de CU13 y que los cambios en archivos compartidos son mínimos (`CodigoError`, `Servidor` y `01_esquema.sql`). `mvn verify` en verde.
