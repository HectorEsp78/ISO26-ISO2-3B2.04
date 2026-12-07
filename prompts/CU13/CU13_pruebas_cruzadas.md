# CU13 · Pruebas cruzadas

- **Herramienta:** Claude (asistente de IA) con la skill común `Skills/pruebas-cu` (DEC-096), 02/12/2026.
- **Responsable de las pruebas:** Héctor Espinosa Navarro. Implementación del CU13: Álvaro Braojos Martín (DEC-052).

## Prompt

> Quiero que me ayudes a realizar las pruebas cruzadas para el CU13 de mi compañero Álvaro utilizando la skill de
> `Skills/pruebas-cu/`.

Contexto que se le dio al asistente:

- Seguir los 4 pasos de la skill: valores de prueba, combinarlos (Each Use), escribir el test
  (JUnit 6) e informes (Surefire + JaCoCo), con la aprobación del responsable antes de programar.
- Fuentes: especificación `docs/casos-de-uso/CU13/`, `DECISIONS.md` (DEC-042 a DEC-046 y DEC-062
  a DEC-066) y el código ya fusionado en `develop`.
- No tocar los tests ni el código de Álvaro: las pruebas van en clases nuevas.
- Sin dependencias nuevas (sin Mockito), cobertura de ramas mínima del 75 %.

## Qué se generó

- Pasos 1 y 2: algunas partes del código de los casos de prueba, aprobadas por Héctor. No hicieron falta casos
  de caja blanca: ninguna clase del CU13 quedaba por debajo del 75 % de ramas.
- Informe en Markdown para la página «Informes de pruebas» de la wiki.
