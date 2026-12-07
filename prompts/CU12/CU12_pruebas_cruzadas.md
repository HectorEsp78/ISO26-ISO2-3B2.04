# CU12 · Pruebas cruzadas (issue #73)

- **Herramienta:** Claude (asistente de IA) con la skill común `Skills/pruebas-cu` (DEC-096), 02/12/2026.
- **Responsable de las pruebas:** Álvaro Braojos Martín. Implementación del CU12: Héctor Espinosa Navarro (DEC-052).

## Prompt

> Hacer la disciplina de Pruebas del CU12 de Héctor (issue #73) siguiendo la skill de Óscar
> que está en `Skills/pruebas-cu`.

Contexto que se le dio al asistente:

- Seguir los 4 pasos de la skill: valores de prueba, combinarlos (Each Use), escribir el test
  (JUnit 6) e informes (Surefire + JaCoCo), con la aprobación del responsable antes de programar.
- Fuentes: especificación `docs/casos-de-uso/CU12/`, `DECISIONS.md` y el código ya fusionado.
- No tocar los tests ni el código de Héctor: las pruebas van en clases nuevas.
- Sin dependencias nuevas (sin Mockito), cobertura de ramas mínima del 75 %.

## Qué se generó

- Pasos 1 y 2: 62 casos `CP-CU12-01` a `CP-CU12-62`, aprobados por Álvaro. En el paso 4 se
  añadieron 5 casos de caja blanca (`CP-CU12-63` a `CP-CU12-67`) para cubrir las
  ramas de `GestorPacientesCliente` que quedaban.
- `servidor/.../pacientes/PacienteServicePruebasCU12Test.java` (54 tests) y
  `cliente/.../logica/GestorPacientesClientePruebasCU12Test.java` (13 tests).
- Informe en Markdown para la página «Informes de pruebas» de la wiki.

Los tests se revisaron y se ejecutaron con `mvn verify` (todo en verde, 0 defectos).
