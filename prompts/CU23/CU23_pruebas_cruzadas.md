# CU23 · Pruebas cruzadas de autenticación (uso de IA)

- **Herramienta:** Claude (asistente de IA con skill `pruebas-cu`), 15/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.

## Prompt

> `/pruebas-cu CU23`

Contexto aplicado:

- La skill `pruebas-cu`, el diseño de CU23 (`docs/diseno/CU23/CU23_Diseno.md`), `DECISIONS.md` (`DEC-160` a `DEC-163`, `DEC-033`, `DEC-052`, `DEC-060`, `DEC-096`) y el código de CU23 de Carla (`comun`, `servidor` y `cliente`).
- Mi aprobación explícita de los Pasos 1 y 2 (`CP-CU23-01` a `CP-CU23-36`) antes de escribir las pruebas JUnit 6.

## Qué hizo la IA

- Diseñó los 36 casos de prueba con partición en clases de equivalencia, valores límite (AVL) y criterio Each Use con aislamiento de inválidas.
- Implementó los tests en JUnit 6 (sin Mockito, con stubs propios, `Clock.fixed`, H2 y `ServerSocket(0)`) en 9 clases `*PruebasCU23Test.java` repartidas entre `comun`, `servidor` y `cliente`, sin modificar el código de producción ni los tests existentes de la autora.
- Ejecutó `mvn verify`, extrajo las métricas reales de Surefire (49/49 ejecuciones en verde) y JaCoCo (`comun` 88.5 %, `servidor` 86.3 %, `cliente` 95.7 % de ramas) y redactó el informe colapsado para la página «Informes de pruebas» de la Wiki.

## Qué he revisado yo

- Que los casos cubren los flujos principales, las reglas de negocio (`RN-01` a `RN-06`), los valores límite (longitudes 1/20 y 1/128, 4.º y 5.º fallo, bloqueo expirado en límite exacto, puertos 1/65535) y los errores de red/protocolo, con trazabilidad `CP-CU23-nn` en cada test.
- Que `mvn verify` y los informes de Surefire y JaCoCo coinciden con las métricas reflejadas en la Wiki y que no se ha modificado código de producción.

## Revisión por otra persona y CI

- PR pendiente de revisión por Carla; check `build` pendiente.
