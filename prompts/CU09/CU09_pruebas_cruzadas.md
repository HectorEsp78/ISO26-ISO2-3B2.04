# CU09 · Pruebas cruzadas

- **Herramienta:** Claude (asistente de IA) con la skill común `pruebas-cu` (DEC-096), 02/12/2026 – 03/12/2026.
- **Responsable de las pruebas:** Óscar Carrasco Ramírez. Implementación del CU09: Carla Dacuña Fernández (DEC-052, DEC-096).

## Prompt

> /pruebas-cu C09

Contexto e indicaciones adicionales proporcionadas al asistente durante la sesión:

- Seguir los 4 pasos de la skill `pruebas-cu`: valores de prueba (clases de equivalencia y valores límite), combinación Each Use con aislamiento de inválidas, implementación en JUnit 6 e informes (Surefire + JaCoCo), deteniéndose para aprobación tras los pasos 1 y 2.
- Fuentes: especificación `docs/casos-de-uso/CU09/CU09_Gestionar_informes.pdf`, `DECISIONS.md` (`DEC-033`, `DEC-052`, `DEC-055`, `DEC-060`, `DEC-068` a `DEC-073`, `DEC-093`, `DEC-096`) y el código fusionado en `develop` (`comun`, `servidor` y `cliente`).
- Sin nuevas dependencias (sin Mockito), cobertura de ramas mínima del 75 % (excluyendo `cliente.presentacion` según `DEC-060`).
- Tras detectar 3 defectos reales en producción durante la ejecución de las pruebas cruzadas (`DEC-052`), se revisaron en detalle y se indicó al asistente corregirlos para explicar los arreglos en la Pull Request.
- Generar el informe final en formato Markdown listo para la página «Informes de pruebas» de la wiki (en lugar de ficheros en `docs/pruebas/`) y comprobar compatibilidad tras la integración de las pruebas de CU13.

## Qué se generó

- Pasos 1 y 2: 62 casos de prueba trazables (`CP-CU09-01` a `CP-CU09-62`: 20 válidos Each Use y 42 inválidos/excepción aislados), aprobados por Óscar antes de escribir código. No hicieron falta casos de caja blanca (cobertura de ramas del 96.7 % en `comun`, 93.3 % en `servidor` y 95.6 % en `cliente`).
- Ampliación trazable (`@Nested`, `@DisplayName` y `@ParameterizedTest`) en los tests JUnit 6 de CU09 de los tres módulos (`ValidadorInformeTest`, `ProtocoloInformesTest`, `InformeServiceTest`, `InformeDAOTest`, `AlmacenImagenesTest`, `OperacionesInformesTest`, `ServidorInformesTest`, `GestorInformesClienteTest`, `ServicioInformesEnMemoriaTest`, `ServicioInformesSocketTest`, `FabricaServicioInformesTest`), sumando 217 tests de CU09 en 12 clases.
- Corrección de 3 defectos detectados por las pruebas cruzadas:
  - `DEF-CU09-01` (`CP-CU09-14`) y `DEF-CU09-02` (`CP-CU09-46`) en `servidor/.../InformeService.java`: `buscarInformes` no normalizaba el DNI/NIE a mayúsculas ni validaba su formato en el servidor (`DEC-055`, `DEC-070`).
  - `DEF-CU09-03` (`CP-CU09-51`) en `cliente/.../ServicioInformesEnMemoria.java`: `subirImagen` no comprobaba que la prueba estuviera `REALIZADA` (`RN-01`, `DEC-073`).
- Informe en Markdown para la página «Informes de pruebas» de la wiki.

Las pruebas y los arreglos se verificaron con `mvn verify` y `mvn surefire-report:report-only` (todo en verde en los 3 módulos, incluyendo la compatibilidad con las pruebas cruzadas de CU13).
