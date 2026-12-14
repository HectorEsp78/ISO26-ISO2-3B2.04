# CU11 · Pruebas cruzadas de estadísticas del médico

- **Herramienta:** Claude (asistente de IA) con la skill común `Skills/pruebas-cu` (DEC-096), 13/12/2026.
- **Responsable de las pruebas:** Alberto Calvo De Mora Riballo. Implementación del CU11: Álvaro Braojos Martín (DEC-052).

## Prompt

> Quiero que hagas las pruebas cruzadas para el CU11 de mi compañero Álvaro, siguiendo la skill de
> `Skills/pruebas-cu/` y la especificación del CU11 como guía.

Contexto que se le dio al asistente:

- Seguir los 4 pasos de la skill: valores de prueba, combinarlos (Each Use), escribir el test
  (JUnit 6) e informes (Surefire + JaCoCo), con la aprobación del responsable antes de programar.
- Fuentes: especificación `docs/casos-de-uso/CU11/`, `DECISIONS.md` (DEC-129 a DEC-132) y el código y las
  pruebas ya fusionados en `develop` (`CP-CU11-01` a `CP-CU11-74`, PR #195 servidor y #196 cliente).
- No tocar los tests ni el código de Álvaro: las pruebas van en clases nuevas (`*PruebasCU11Test`), con
  identificadores desde `CP-CU11-75`, y se centran en lo que las existentes no cubren.
- Sin dependencias nuevas (sin Mockito), cobertura de ramas mínima del 75 %.

## Qué hizo la IA

- Analizó la especificación, las decisiones y las 74 pruebas previas de Álvaro, y diseñó los Pasos 1 y 2
  (clases de equivalencia, valores límite y Each Use con cada valor inválido aislado). Los presentó a
  Alberto y no escribió ningún test hasta que los aprobó.
- Implementó 9 clases nuevas con 67 casos (`CP-CU11-75` a `CP-CU11-141`), sin modificar el código de
  producción ni los tests existentes:
  - `comun`: `ValidadorEstadisticasPruebasCU11Test`, `ProtocoloEstadisticasPruebasCU11Test`,
    `LineasEstadisticasPruebasCU11Test`.
  - `servidor`: `CalculadoraEstadisticasPruebasCU11Test`, `EstadisticasServicePruebasCU11Test` y
    `OperacionesEstadisticasPruebasCU11Test` (con H2, reutilizando `BaseDatosEstadisticas` sin cambiarla).
  - `cliente`: `GestorEstadisticasClientePruebasCU11Test`, `FormatosYMensajesEstadisticasPruebasCU11Test`
    y `ServicioEstadisticasPruebasCU11Test`.
- Comprobó antes de entregar que los tests sin base de datos pasan y que la combinación de errores por
  sockets responde lo esperado. Documentó en el informe una observación sobre el orden de los errores
  cuando una petición tiene varios a la vez (sin impacto en la especificación).

## Qué he revisado yo

- Que los 67 casos aprobados no repiten los de Álvaro y que los identificadores continúan desde
  `CP-CU11-75` sin solaparse.
- Que quedan cubiertos los flujos, las reglas de negocio (`RN-01` a `RN-06`), los flujos alternativos
  (`FA-01` a `FA-07`) y los criterios de aceptación que se pueden comprobar en automático.
- Que `mvn clean verify` pasa en verde en los tres módulos y que las cifras del informe coinciden con
  las de Surefire y JaCoCo.

## Revisión por otra persona y CI

- PR en `feature/pruebas-CU11` pendiente de revisión y check `build` en GitHub Actions.
