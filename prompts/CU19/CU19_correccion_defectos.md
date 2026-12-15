# CU19 · Corrección de los defectos de las pruebas cruzadas

- **Herramienta:** Claude (asistente de IA), 15/12/2026.
- **Responsable:** Héctor Espinosa Navarro. Implementación original del CU19: Pablo Pardo Sánchez.

## Prompt

> si hace falta crea una rama bugfix/... para arreglar errores

Contexto: los 7 defectos (`DEF-CU19-01` a `07`) que habían detectado las pruebas cruzadas, la especificación del CU19
y las decisiones DEC-169 a DEC-173.

## Qué se generó

- Correcciones en `comun`, `servidor` y `cliente` para los 7 defectos, y para `DEF-CU19-08`, visto al leer la pantalla.
- Se quitan los `@Disabled` de los 10 casos y se añaden 4 de regresión (`CP-CU19-117` a `120`).
- Cambian dos comprobaciones de los tests de Pablo, que daban por bueno el comportamiento con defecto: una en
  `ManejadorPeticionesAuditoriaTest` (`DEF-CU19-02`) y otra en `OperacionesAuditoriaTest` (`DEF-CU19-03`).
