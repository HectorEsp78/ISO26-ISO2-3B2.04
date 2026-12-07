# CU12 · Plan de pruebas y pruebas unitarias del autor (issue #73)

- **Herramienta:** Claude Code (asistente de IA), 30/11/2026.
- **Responsable:** Héctor Espinosa Navarro.
- **PR:** #75 (pruebas de `comun` y `servidor`) y #74 (pruebas del cliente).
- Las pruebas cruzadas de Álvaro están en `CU12_pruebas_cruzadas.md`.

## Prompt

Primero pedí ayuda para programar las pruebas yo mismo, solo con el temario:

> observa y analiza los siguientes dos ficheros: /home/hector/Desktop/Universidad/3o/iso2/P.01.03-Calidad_Prod_SW_ESP-v1.15.pdf y /home/hector/Desktop/Universidad/3o/iso2/S.04.01-JUnitESP-v1.15.pdf, se corresponden con el temario de pruebas unitarias que se aplica a este proyecto. quiero que me ayudes a programar las pruebas para mi Caso de Uso 12 utilizando ÚNICAMENTE los contenidos de dicho temario. entendido? quiero que propongas código dentro del editor según voy escribiendo código

Después, el plan de pruebas:

> no deberíamos hacer un documento de pruebas del CU12? con todos los valores límite, etc etc?

Y por último, los tests:

> ahora quiero que me ayudes a escribir los tests teniendo en cuenta el temario de los PDF: /home/hector/Desktop/Universidad/3o/iso2/S.04.01-JUnitESP-v1.15.pdf y /home/hector/Desktop/Universidad/3o/iso2/P.01.03-Calidad_Prod_SW_ESP-v1.15.pdf. propón ideas y yo las escribiré a mi manera.


Cuando el asistente preguntó, elegí poner los tests de `comun` y el plan de pruebas en `feature/CU12-servidor`.

## Qué se generó

- `docs/pruebas/CU12/Plan_de_Pruebas_CU12.docx` y `.pdf`: clases de equivalencia, valores límite, casos de prueba con su origen (CA, FA, RN o DEC), trazabilidad, informe de ejecución y cobertura, y el método JUnit de cada caso.
- Los tests de `comun`, `servidor` y `cliente`, rehechos desde cero según S.04.01 y P.01.03:
  - mismo paquete que la clase probada y nombre `Clase + Test`;
  - `@BeforeEach` y `@AfterEach`;
  - un `@Test` por caso con `@DisplayName` que empieza por el ID del caso;
  - estructura Preparar / Ejecutar / Comprobar y solo los asserts del temario.
- H2 en memoria en modo MySQL para la base de datos (DEC-093) y `Clock.fixed` para la fecha. Sin librerías de simulación: lambdas y clases anónimas.

## Qué he revisado yo

- Que los tests siguen la estructura y los asserts de las diapositivas.
- Que los casos del plan coinciden con los tests y con la especificación de CU12.
- Que `mvn verify` pasa y la cobertura de ramas llega al 75 %.
