# CU18 · Corrección de los defectos de las pruebas cruzadas

- **Herramienta:** Claude (asistente de IA), 15/12/2026.
- **Responsable:** Carla. Implementación original del CU18: Óscar Carrasco Ramírez, que está de acuerdo en que yo corrija los defectos.

## Prompt

> arregla los defectos que hemos encontrado en el CU18

Contexto que se le dio al asistente: los 5 defectos (`DEF-CU18-01` a `05`, issues #282 a #286) que detectaron las
pruebas cruzadas (#281), la especificación de CU18 y el código de CU18 de Óscar. Las correcciones van en una rama
`bugfix/CU18-defectos`, un commit por defecto, y las subo yo.

## Qué se generó

- Correcciones en `comun`, `servidor` y `cliente`:
  - `DEF-CU18-01` (#282): el usuario guarda el nombre completo y la fecha de alta (asignada por el servidor), con el
    protocolo, el DAO, el esquema SQL y la pantalla adaptados.
  - `DEF-CU18-03` (#284): permiso asignado a tres operaciones de CU10 que no lo tenían.
  - `DEF-CU18-04` (#285): con el catálogo de permisos vacío ya no se aceptan todas las operaciones.
  - `DEF-CU18-05` (#286): el modo memoria del cliente iguala al servidor el catálogo, la matriz de roles y la búsqueda
    de identificadores.
- `DEF-CU18-02` (#283) se resuelve corrigiendo la especificación (identificador de 3 a 20 caracteres, versión 0.2) y no
  el código, porque `usuario.id` y el login de CU23 son `VARCHAR(20)`.
- Se quitan los `@Disabled` de los 8 casos que documentaban los defectos y se añaden 7 de regresión
  (`CP-CU18-98` a `104`). `CP-CU18-05` cambia a «21 caracteres → `CAMPO_NO_VALIDO`».

## Qué he revisado yo

- Que cada defecto tiene su commit con `(#n)` y que `mvn clean verify` pasa en `comun`, `servidor` y `cliente` (108 tests de CU18).
- La pantalla de roles y permisos con el servidor real y la MySQL migrada: columnas nuevas, búsqueda por nombre, alta sin
  nombre y modificar conservando la fecha de alta.

## Revisión por otra persona y CI

- PR #290 fusionada en `develop`.
