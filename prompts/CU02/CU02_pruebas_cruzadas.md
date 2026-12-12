# CU02 · Pruebas cruzadas

- **Herramienta:** Claude (asistente de IA) con la skill común `pruebas-cu` (DEC-096), 07/12/2026.
- **Responsable de las pruebas:** Óscar Carrasco Ramírez. Implementación del CU02: Carla Dacuña Fernández (DEC-052, DEC-096).

## Prompt

> /pruebas-cu CU02

Contexto e indicaciones proporcionadas al asistente durante la sesión:

- Seguir los 4 pasos de la skill `pruebas-cu`: valores de prueba (clases de equivalencia y valores límite), combinación Each Use con aislamiento de inválidas, implementación en JUnit 6 e informes (Surefire + JaCoCo), deteniéndose para aprobación tras los pasos 1 y 2.
- Fuentes: especificación `docs/casos-de-uso/CU02/CU02_Enviar_notificacion.pdf`, `DECISIONS.md` (`DEC-033`, `DEC-052`, `DEC-058`, `DEC-060`, `DEC-069`, `DEC-093`, `DEC-096`, `DEC-103` a `DEC-107`) y el código fusionado en `develop` (`comun`, `servidor` y `cliente`).
- No modificar los tests ni el código de producción del autor: las pruebas cruzadas se añaden en clases nuevas.
- Sin nuevas dependencias (sin Mockito), cobertura de ramas mínima del 75 % (excluyendo `cliente.presentacion` según `DEC-060`).
- Generar el informe final en Markdown para la página «Informes de pruebas» de la wiki.

## Qué se generó

- Pasos 1 y 2: 29 casos de prueba trazables (`CP-CU02-01` a `CP-CU02-29`: 10 válidos Each Use y 19 inválidos/excepción aislados), aprobados antes de escribir código. No hicieron falta casos de caja blanca (cobertura de ramas del 87.7 % en `comun`, 92.4 % en `servidor` y 82.0 % en `cliente`).
- `servidor/src/test/java/es/uclm/esi/iso2/servidor/notificaciones/NotificacionServicePruebasCU02Test.java` (30 tests) y `cliente/src/test/java/es/uclm/esi/iso2/cliente/logica/GestorNotificacionesClientePruebasCU02Test.java` (8 tests).
- Informe en Markdown para la página «Informes de pruebas» de la wiki.

Las pruebas se ejecutaron con `mvn verify` y `mvn -o org.apache.maven.plugins:maven-surefire-report-plugin:3.6.1:report-only` (todo en verde en los 3 módulos, 0 defectos detectados).
