# CU05 · Pruebas cruzadas

- **Herramienta:** Claude (asistente de IA) con la skill común `Skills/pruebas-cu` (DEC-096), 13–14/12/2026.
- **Responsable de las pruebas:** Héctor Espinosa Navarro. Implementación del CU05: Pablo Pardo Sánchez (DEC-052).

## Prompt

> Vamos a hacer ahora las pruebas cruzadas para el CU05 de Pablo, usa la misma skill y el mismo
> procedimiento.

Contexto que se le dio al asistente:

- Seguir los 4 pasos de la skill: valores de prueba, combinarlos (Each Use), escribir el test
  (JUnit 6) e informes (Surefire + JaCoCo), con la aprobación del responsable antes de programar.
- Fuentes: especificación `docs/casos-de-uso/CU05/`, `DECISIONS.md` (DEC-143 a DEC-146) y el
  código ya fusionado en `develop`.
- No tocar los tests ni el código de Pablo: las pruebas van en clases nuevas.
- Sin dependencias nuevas (sin Mockito), cobertura de ramas mínima del 75 %.

## Qué se generó

- Pasos 1 y 2: 57 casos de prueba (`CP-CU05-101` a `CP-CU05-157`, para no coincidir con los
  `CP-CU05-01` a `30` del autor), aprobados por Héctor.
- Paso 3: tres clases nuevas, `ConsultaSeguimientosServicePruebasCU05Test` y
  `ConsultaSeguimientosDAOPruebasCU05Test` (servidor) y
  `GestorConsultaSeguimientosClientePruebasCU05Test` (cliente).
- Paso 4: los 57 casos pasan en verde sin tocar código de producción, y la cobertura de ramas
  supera el 75 % en los tres módulos. No hicieron falta casos de caja blanca.
- Informe en Markdown para la página «Informes de pruebas» de la wiki.
