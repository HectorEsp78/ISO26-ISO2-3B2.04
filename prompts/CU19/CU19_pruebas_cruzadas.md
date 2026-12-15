# CU19 · Pruebas cruzadas

- **Herramienta:** Claude (asistente de IA) con la skill común `Skills/pruebas-cu` (DEC-096), 15/12/2026.
- **Responsable de las pruebas:** Héctor Espinosa Navarro. Implementación del CU19: Pablo Pardo Sánchez (DEC-052).

## Prompt

> haz todo lo que puedas hacer tú y luego mme dices y me das los comandos para hacer commit y push (NO LO HAGAS TU)
> utiliza las ramas correspondientes, no te equivoques

> Aprobado

> quiero que generes el informe de pruebas tal cual están hechos los otros informes

El encargo salió de repasar con el asistente el Acta 9, donde las pruebas cruzadas del CU19 estaban pendientes.

Contexto que usó el asistente:

- Los 4 pasos de la skill: valores de prueba, combinarlos (Each Use), escribir el test (JUnit 6) e informes
  (Surefire + JaCoCo), con la aprobación del responsable antes de programar.
- Fuentes: especificación `docs/casos-de-uso/CU19/`, `docs/diseno/CU19/`, `DECISIONS.md` (DEC-169 a DEC-173) y el
  código fusionado en `develop`.
- No tocar los tests ni el código de Pablo: las pruebas van en clases nuevas, sin Mockito.

## Qué se generó

- Pasos 1 y 2: 46 casos de `comun` y `servidor` (`CP-CU19-61` a `106`) y, al fusionarse el cliente (PR #293), 10 más
  (`107` a `116`). Héctor aprobó los dos bloques antes de programarlos.
- Paso 3: diez clases nuevas `*PruebasCU19Test`.
- Paso 4: 46 casos en verde y 10 con `@Disabled`, porque fallan por 7 defectos (`DEF-CU19-01` a `07`).
- Informe para la página «Informes de pruebas 2» de la wiki.
