# CU21 · Pruebas cruzadas de estadísticas globales (issue #197)

- **Herramienta:** Claude (asistente de IA) con la skill común `Skills/pruebas-cu` (DEC-096), 13/12/2026.
- **Responsable de las pruebas:** Óscar Carrasco Ramírez. Implementación de CU21: Carla Dacuña Fernández (DEC-052).

## Prompt

> `/pruebas-cu CU21`
>
> Antes, revisa si hay algún test que colisiona entre sí.
>
> Añade los que falten y modifica los existentes si es necesario, lo más importante es que esté todo implementado.
>
> Modifica la cabecera del archivo md para que sea con `<details><summary><strong>...</strong></summary>` siguiendo el formato de la wiki.

Contexto que se le dio al asistente:

- La skill `pruebas-cu` (4 pasos: valores de prueba, combinarlos con Each Use, escribir los tests en JUnit 6 tras aprobación humana e informes Surefire + JaCoCo).
- La especificación `docs/casos-de-uso/CU21/CU21_Generar_estadisticas_globales.pdf`, `DECISIONS.md` (`DEC-133` a `DEC-136`) y el código y pruebas unitarias ya existentes de CU21 (`CP-CU21-01` a `CP-CU21-55`) en `comun`, `servidor` y `cliente`.
- Sin dependencias nuevas (Java puro + JUnit 6 + H2 en memoria) y cobertura de ramas mínima del 75 % (`DEC-033`, `DEC-060`).

## Qué hizo la IA

- Analizó la especificación, las decisiones y las 10 clases de test unitario previas de la autora (`CP-CU21-01..55`), verificando que no existieran colisiones técnicas ni de identificadores.
- Diseñó los Pasos 1 y 2 con partición en clases de equivalencia, valores límite (AVL) y criterio Each Use con aislamiento de inválidas, y los sometió a revisión antes de tocar código.
- Implementó 7 clases nuevas de pruebas cruzadas complementarias (`CP-CU21-56` a `CP-CU21-80`, sin solapar IDs ni modificar el código de producción):
  - `comun`: `LineaUsoMedicoPruebasCU21Test`, `ProtocoloEstadisticasGlobalesPruebasCU21Test`.
  - `servidor`: `EstadisticasGlobalesServicePruebasCU21Test`, `UsoMedicosDAOPruebasCU21Test`, `OperacionesEstadisticasGlobalesPruebasCU21Test`.
  - `cliente`: `GestorEstadisticasGlobalesClientePruebasCU21Test`, `ServicioEstadisticasGlobalesPruebasCU21Test`.
- Ejecutó `mvn verify` y `mvn surefire-report:report-only` (106 tests de CU21 pasados, 0 fallos, 0 defectos; 100 % de cobertura de líneas e instrucciones en las clases de CU21 y > 83 % de ramas en los tres módulos) y generó el informe Markdown listo para la wiki.

## Qué he revisado yo

- Que no existen colisiones entre los nuevos tests y los existentes, y que los identificadores continúan desde `CP-CU21-56` sin solaparse.
- Que quedan cubiertos todos los flujos, reglas de negocio (`RN-02` a `RN-08`), valores límite y flujos alternativos (`FA-01` a `FA-07`) de CU21.
- Que `mvn verify` pasa en verde en los tres módulos y que las métricas de Surefire y JaCoCo del informe coinciden con los archivos generados.

## Revisión por otra persona y CI

- PR en `feature/pruebas-CU21` pendiente de revisión y check `build` en GitHub Actions.
