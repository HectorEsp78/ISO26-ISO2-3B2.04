# CU06 · Pruebas cruzadas

- **Herramienta:** Claude (asistente de IA) con la skill común `Skills/pruebas-cu` (DEC-096), 06/12/2026.
- **Responsable de las pruebas:** Alberto Calvo De Mora Riballo. Implementación del CU06: Pablo Pardo Sánchez (DEC-052).

## Prompt

> Quiero que me ayudes a realizar las pruebas cruzadas para el CU06 de mi compañero Pablo utilizando la skill de
> `Skills/pruebas-cu/` y la documentación de Álvaro como guía.

Contexto que se le dio al asistente:

- Seguir los 4 pasos de la skill: valores de prueba, combinarlos (Each Use), escribir el test
  (JUnit 6) e informes (Surefire + JaCoCo), con la aprobación del responsable antes de programar.
- Fuentes: especificación `docs/casos-de-uso/CU06/`, `DECISIONS.md` (DEC-081 a DEC-087) y el código ya
  fusionado en `develop` (PR #83 servidor y #88 cliente).
- No tocar los tests ni el código de Pablo: las pruebas van en clases nuevas (`*PruebasCU06Test`).
- Sin dependencias nuevas (sin Mockito), cobertura de ramas mínima del 75 %.

## Qué se generó

- Pasos 1 y 2: tabla de casos `CP-CU06-nn` (Each Use más cada valor inválido aislado), aprobada por Alberto
  antes de escribir ningún test.
- Cuatro clases de test nuevas: `ValidadorSolicitudPruebasCU06Test` (`comun`),
  `SolicitudServicePruebasCU06Test` y `OperacionesSolicitudesPruebasCU06Test` (`servidor`) y
  `GestorSolicitudesClientePruebasCU06Test` (`cliente`).
- Informe en Markdown para la página «Informes de pruebas» de la wiki.
