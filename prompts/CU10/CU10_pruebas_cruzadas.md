# CU10 · Pruebas cruzadas (issue del CU10 de Alberto)

- **Herramienta:** Claude (asistente de IA) con la skill común `Skills/pruebas-cu` (DEC-052), 06/12/2026.
- **Responsable de las pruebas:** Pablo Pardo Sánchez. Implementación del CU10: Alberto Calvo de Mora Riballo (DEC-052).

## Prompt

> Quiero que me ayudes a realizar las pruebas cruzadas para el CU10 de mi compañero Alberto utilizando la skill de Skills/pruebas-cu/ y la documentación de Álvaro como guía.
>
> Contexto que se le dio al asistente:
> * Seguir los 4 pasos de la skill: valores de prueba, combinarlos (Each Use), escribir el test (JUnit 6) e informes (Surefire + JaCoCo), con la aprobación del responsable antes de programar.
> * Fuentes: especificación docs/casos-de-uso/CU10/, DECISIONS.md (DEC-074 a DEC-080, DEC-090) y el código ya fusionado en develop.
> * No tocar los tests ni el código de Alberto ni Pablo: las pruebas van en clases nuevas (*PruebasCU10Test).
> * Sin dependencias nuevas (sin Mockito), cobertura de ramas mínima del 75 %.

## Qué se generó

- Pasos 1 y 2: matriz de casos `CP-CU10-01` a `CP-CU10-33`, aprobada antes de programar.
- `comun/src/test/java/es/uclm/esi/iso2/comun/dominio/ValidadorPruebaPruebasCU10Test.java`
- `comun/src/test/java/es/uclm/esi/iso2/comun/protocolo/ProtocoloPruebasPruebasCU10Test.java`
- `servidor/src/test/java/es/uclm/esi/iso2/servidor/pruebas/PruebaServicePruebasCU10Test.java`
- `servidor/src/test/java/es/uclm/esi/iso2/servidor/red/OperacionesPruebasPruebasCU10Test.java`
- `cliente/src/test/java/es/uclm/esi/iso2/cliente/logica/GestorPruebasClientePruebasCU10Test.java`
- `cliente/src/test/java/es/uclm/esi/iso2/cliente/servicio/ServicioPruebasEnMemoriaPruebasCU10Test.java`

Los tests se revisaron y se ejecutaron con `mvn verify` (todo en verde, 0 defectos, cobertura de ramas ≥ 75 % en los 3 módulos).
