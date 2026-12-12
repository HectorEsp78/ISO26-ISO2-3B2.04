# CU14 · Pruebas cruzadas

- **Herramienta:** Claude (asistente de IA) con la skill común `Skills/pruebas-cu` (DEC-096), 11/12/2026.
- **Responsable de las pruebas:** Héctor Espinosa Navarro. Implementación del CU14: Pablo Pardo Sánchez (DEC-052).

## Prompt

> Ahora me vas a ayudar a hacer las pruebas cruzadas para el CU14 con la misma skill que la última vez
> (`Skills/pruebas-cu/`) y de la misma manera que la última vez.

Contexto que se le dio al asistente:

- Seguir los 4 pasos de la skill: valores de prueba, combinarlos (Each Use), escribir el test
  (JUnit 6) e informes (Surefire + JaCoCo), con la aprobación del responsable antes de programar.
- Fuentes: especificación `docs/casos-de-uso/CU14/`, `DECISIONS.md` (DEC-044, DEC-108 y DEC-117
  a DEC-123) y el código ya fusionado en `develop`.
- No tocar los tests ni el código de Pablo: las pruebas van en clases nuevas.
- Sin dependencias nuevas (sin Mockito), cobertura de ramas mínima del 75 %.

## Qué se generó

- Pasos 1 y 2: 156 casos de prueba, aprobados por Héctor.
- Paso 3: tres clases nuevas, `AgendaServicePruebasCU14Test` y `CitaServiceAgendaPruebasCU14Test`
  (servidor) y `GestorAgendasClientePruebasCU14Test` (cliente).
- Paso 4: al ejecutarlas fallaron 2 casos que comprobaban dos posibles defectos del código de
  producción: cambiar franjas de una agenda de fecha pasada (RN-06) y el mensaje de fecha pasada
  del cliente, que habla de citas. Héctor decidió quitar esos dos casos y no documentarlos; quedan
  154 casos, todos en verde, y la cobertura de ramas supera el 75 % en los tres módulos. No hicieron
  falta casos de caja blanca.
- Informe en Markdown para la página «Informes de pruebas» de la wiki.
