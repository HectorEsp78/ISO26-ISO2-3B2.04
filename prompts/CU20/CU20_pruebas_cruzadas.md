# CU20 · Pruebas cruzadas de integración con sistemas hospitalarios

- **Herramienta:** Claude (asistente de IA) con la skill común `Skills/pruebas-cu` (DEC-096), 15/12/2026.
- **Responsable de las pruebas:** Alberto Calvo De Mora Riballo. Implementación del CU20: Álvaro Braojos Martín (DEC-052).

## Prompt

> vale, ahora quiero que hagas las pruebas cruzadas de alavro que es el CU20 como hemos hecho siempre

Contexto que se le dio al asistente:

- «Como siempre» es seguir los 4 pasos de la skill `Skills/pruebas-cu/`: valores de prueba, combinarlos
  (Each Use), escribir el test (JUnit 6) e informes (Surefire + JaCoCo), con la aprobación del
  responsable antes de programar.
- Fuentes: especificación `docs/casos-de-uso/CU20/`, `DECISIONS.md` (DEC-153 a DEC-158) y el código y las
  pruebas ya fusionados en `develop` (`CP-CU20-01` a `CP-CU20-78`).
- No tocar los tests ni el código de Álvaro: las pruebas van en clases nuevas (`*PruebasCU20Test`), con
  identificadores desde `CP-CU20-79` y centradas en lo que las existentes no cubren.
- Sin dependencias nuevas (sin Mockito), cobertura de ramas mínima del 75 %.

## Qué hizo la IA

- Analizó la especificación, las decisiones y las 78 pruebas previas de Álvaro, y diseñó los Pasos 1 y 2
  (clases de equivalencia, valores límite y Each Use con cada valor inválido aislado): 121 casos
  propuestos. Los presentó a Alberto y no escribió ningún test hasta que los aprobó.
- Alberto aprobó los casos con un cambio: los 5 marcados como «posible defecto» (`CP-CU20-121`,
  `122`, `161`, `162` y `192`) no se escriben como tests, porque harían fallar `mvn verify` por código
  del autor que no se debe corregir (DEC-052); quedan como observaciones en el informe.
- Implementó 11 clases nuevas con 116 casos (`CP-CU20-79` a `CP-CU20-199`, salvo esos cinco), sin
  modificar el código de producción ni los tests existentes:
  - `comun`: `ValidadorSistemaExternoPruebasCU20Test` y `ProtocoloIntegracionPruebasCU20Test`.
  - `servidor`: `AdaptadorSimuladoPruebasCU20Test`, `IntegracionServicePruebasCU20Test` y
    `OperacionesIntegracionPruebasCU20Test` (con H2, reutilizando `BaseDatosIntegracion` sin cambiarla) y
    `ServidorIntegracionPruebasCU20Test` (servidor completo por sockets).
  - `cliente`: `GestorIntegracionesClientePruebasCU20Test`, `FormatosYMensajesIntegracionPruebasCU20Test`,
    `ServicioIntegracionEnMemoriaPruebasCU20Test`, `ServicioIntegracionSocketPruebasCU20Test` y
    `FabricaServicioIntegracionPruebasCU20Test`.
- Comprobó antes de entregar que los tests sin base de datos pasan y que los de servicio y operaciones
  pasan con un DAO en memoria; los 43 casos que usan H2 (servicio, operaciones y servidor completo) los valida `mvn clean verify`.
  Documentó en el informe dos observaciones sobre código de Álvaro (orden de los errores por sockets y
  dominio `.invalid` exacto), sin impacto en la especificación funcional.

## Qué he revisado yo

- Que los 116 casos aprobados no repiten los de Álvaro y que los identificadores continúan desde
  `CP-CU20-79` sin solaparse.
- Que quedan cubiertos los flujos, las reglas de negocio (`RN-01` a `RN-07`), los flujos alternativos
  (`FA-01` a `FA-08`) y los criterios de aceptación que se pueden comprobar en automático.
- Que `mvn clean verify` pasa en verde en los tres módulos y que las cifras del informe coinciden con
  las de Surefire y JaCoCo.

## Revisión por otra persona y CI

- PR en `feature/pruebas-CU20` pendiente de revisión y check `build` en GitHub Actions.
