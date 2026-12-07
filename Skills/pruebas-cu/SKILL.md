---
name: pruebas-cu
description: >-
  Diseña, revisa con el usuario, implementa y documenta casos de prueba para un Caso de Uso (CUxx)
  en proyectos Java/Maven con JUnit 6, JaCoCo y Surefire. Usar cuando el usuario pida crear, diseñar,
  unificar o ejecutar pruebas de un caso de uso (p. ej. "pruebas de CU12", "casos de prueba Each Use
  para CU09", "informe de pruebas para la wiki") siguiendo los 4 pasos: 1. valores de prueba,
  2. combinarlos (Each Use), 3. escribir el test (JUnit 6) y 4. informes (Surefire + JaCoCo).
---

# Pruebas de Casos de Uso (`pruebas-cu`)

Procedimiento unificado para diseñar casos de prueba de un Caso de Uso (`CUxx`), validarlos con el usuario antes de tocar código, implementarlos en JUnit 6 y generar el informe final en Markdown listo para la página **«Informes de pruebas»** de la Wiki.

> **Regla de oro — Puerta de aprobación humana obligatoria**: Nunca escribas ni modifiques archivos `.java` de test antes de presentar al usuario los pasos **1. Valores de prueba** y **2. Combinarlos** y recibir su aprobación explícita.

---

## Entrada esperada

- **Caso de Uso obligatorio**: identificador `CUxx` (p. ej. `CU12`, `CU09`). Si el usuario no lo indica, pregúntalo antes de empezar.
- **Módulo opcional**: `comun`, `servidor` o `cliente`. Si no se indica, se cubren todos los módulos del proyecto que participen en el `CUxx` (excluyendo la capa `cliente.presentacion` JavaFX según `DEC-060`).

---

## Fase 0: Análisis del contexto del proyecto

Antes de diseñar ningún caso de prueba, lee y recopila:

1. **Especificación del Caso de Uso**: busca en `docs/casos-de-uso/CUxx/` (`.pdf` o `.docx`) y extrae actores, precondiciones, postcondiciones, flujo principal, flujos alternativos/de excepción, campos/formatos y reglas de negocio (`RN-*`).
2. **Decisiones de arquitectura y calidad**: consulta `DECISIONS.md` (todas las decisiones del `CUxx` y las transversales de pruebas: `DEC-033`, `DEC-035`, `DEC-052`, `DEC-053`, `DEC-060`).
3. **Configuración de build**: revisa `pom.xml` raíz y los `pom.xml` de los módulos afectados (JUnit 6, JaCoCo cobertura de ramas >= 75 % bloqueante, Surefire, exclusiones).
4. **Código fuente y tests existentes**: localiza las clases de producción y los `*Test.java` existentes del `CUxx` para conocer firmas reales, excepciones/códigos de error, dobles ya existentes y evitar duplicar pruebas.

---

## Paso 1: Valores de prueba (Caja negra)

Consulta [metodologia-testing.md](./references/metodologia-testing.md) para los detalles y convenciones de nomenclatura.

Para cada operación, método o flujo relevante del `CUxx`:

1. **Variables, entradas y precondiciones de estado**: enumera todos los parámetros de entrada y estados previos relevantes (p. ej. existencia de entidad, estado activo/inactivo, permisos del actor, disponibilidad).
2. **Partición en Clases de Equivalencia**:
   - Clases válidas: `CEV-1`, `CEV-2`, ...
   - Clases inválidas: `CEI-1`, `CEI-2`, ...
3. **Análisis de Valores Límite (AVL)**:
   - Identifica fronteras exactas de longitudes, rangos numéricos, fechas, colecciones y nulos/vacíos: `AVL-V1` (límite válido) y `AVL-I1` (límite inválido: mín-1, máx+1, etc.).
4. **Reglas de negocio y flujos alternativos / excepción**:
   - Lista las reglas `RN-*` y condiciones compuestas del CU que originan respuestas o códigos de error específicos.

> El refuerzo de **caja blanca** (ramas/decisiones no alcanzadas por caja negra) NO se fuerza en este paso: se aplica solo en el Paso 4 si JaCoCo queda por debajo del 75 % de ramas o deja ramas relevantes sin cubrir.

---

## Paso 2: Combinarlos (Criterio Each Use)

Aplica el criterio **Each Use (Each Choice) con aislamiento de inválidas** (ver [metodologia-testing.md](./references/metodologia-testing.md)):

1. **Casos válidos (Each Use mínimo)**:
   - Combina todas las clases válidas (`CEV`) y límites válidos (`AVL-V`) en el mínimo número de casos de prueba necesarios para que **cada clase/límite válido aparezca al menos una vez** (número de casos válidos = máximo de valores válidos de una misma variable).
2. **Casos inválidos (aislamiento contra enmascaramiento)**:
   - Crea un caso de prueba independiente por cada clase inválida (`CEI`), límite inválido (`AVL-I`) o fallo de precondición/regla de negocio, combinándolo con **valores válidos en el resto de parámetros** para evitar que un error enmascare a otro.
3. **Identificación y trazabilidad**:
   - Asigna un ID único a cada caso: `CP-CUxx-01`, `CP-CUxx-02`, ...
   - Presenta la tabla completa con: `ID`, `Operación / Clase`, `Precondición / Estado`, `Valores de entrada`, `Clases / Límites cubiertos` y `Resultado esperado`.

---

## Puerta de aprobación del usuario (STOP obligatorio)

1. Presenta en la conversación los **Pasos 1 y 2** en formato Markdown limpio (siguiendo las secciones 1 y 2 de [plantilla-wiki.md](./references/plantilla-wiki.md)).
2. Indica brevemente qué clases `*Test.java` se crearán o ampliarán en el Paso 3.
3. **Detente y pide confirmación explícita al usuario** antes de escribir código. Si el usuario pide cambios (añadir/quitar casos, ajustar límites, corregir valores esperados), actualiza la propuesta y vuelve a confirmar.

---

## Paso 3: Escribir el test (JUnit 6)

Ejecuta este paso **únicamente tras la aprobación explícita del usuario**:

1. **Ubicación y organización**:
   - Crea o amplía las clases `*Test.java` en el **paquete espejo** de cada clase bajo prueba dentro de `src/test/java` del módulo correspondiente (`comun`, `servidor` o `cliente`).
   - Si ya existe un `*Test.java` para esa clase, intégrate con él respetando su estilo, helpers y pruebas previas sin romperlas ni duplicarlas.
   - No pruebes la capa `es.uclm.esi.iso2.cliente.presentacion` (JavaFX), excluida por `DEC-060`.
2. **Dependencias y dobles de prueba**:
   - Usa exclusivamente **JUnit 6** (`org.junit.jupiter.api.*`, `org.junit.jupiter.params.*`).
   - **No añadas nuevas dependencias** al `pom.xml` (no añadir Mockito ni librerías externas): implementa stubs/fakes propios en Java puro aprovechando la programación orientada a interfaces del proyecto.
3. **Trazabilidad obligatoria**:
   - Cada caso aprobado `CP-CUxx-nn` debe quedar trazado en `@DisplayName("CP-CUxx-nn: ...")` y/o en comentarios explícitos. Si agrupas casos con `@ParameterizedTest`, incluye el `CP-CUxx-nn` como parámetro y en `@ParameterizedTest(name = "{0}: ...")`.
   - Mantén los tests deterministas (p. ej. `Clock.fixed(...)` para fechas/horas, sin depender de red ni de orden de ejecución).

---

## Paso 4: Ejecución, cobertura e informes (Surefire + JaCoCo)

1. **Ejecución Maven**:
   - Ejecuta desde la raíz del proyecto:
     - `mvn verify`
     - `mvn surefire-report:report-only`
   - Si se acotó a un módulo concreto, puedes iterar con `-pl <modulo> -am`, pero la comprobación final debe ejecutarse con `mvn verify` y `mvn surefire-report:report-only` para asegurar que el build completo y JaCoCo pasan en verde.
2. **Gestión de fallos (Pruebas cruzadas — `DEC-052`)**:
   - Si un test falla por un **error del propio test** (setup incorrecto, aserción mal construida), corrige el test y vuelve a ejecutar.
   - Si un test falla porque el **código de producción incumple la especificación del CU o `DECISIONS.md`**, **NO modifiques el código de producción por tu cuenta**. Detente, reporta el defecto detectado (`CP-CUxx-nn`, resultado esperado vs obtenido, archivo y línea implicados, requisito/RN infringido) y pregunta al usuario si desea corregirlo ahora o documentarlo como defecto/no conformidad en el informe.
3. **Comprobación de cobertura JaCoCo (mínimo 75 % de ramas — `DEC-033` / `DEC-060`)**:
   - Inspecciona `target/site/jacoco/jacoco.csv` (y `jacoco.xml` si necesitas detalle de ramas) en cada módulo implicado.
   - Si la cobertura de **ramas** queda por debajo del 75 % (o `jacoco:check` falla) o quedan ramas relevantes del `CUxx` sin cubrir:
     - Identifica exactamente las ramas no cubiertas.
     - **Propón al usuario los casos adicionales de caja blanca** necesarios (con sus IDs correlativos `CP-CUxx-nn`) y espera su aprobación antes de implementarlos y re-ejecutar Maven.
4. **Recopilación de métricas reales**:
   - Lee los archivos reales generados (nunca inventes ni estimes números):
     - Surefire XML: `<modulo>/target/surefire-reports/TEST-*.xml`
     - JaCoCo CSV: `<modulo>/target/site/jacoco/jacoco.csv`
     - Informes HTML generados: `<modulo>/target/site/surefire.html` (o `surefire-report.html`) y `<modulo>/target/site/jacoco/index.html`.
5. **Entrega del bloque Markdown para la Wiki**:
   - **No crees archivos en `docs/pruebas/`**.
   - Devuelve en la conversación el bloque Markdown completo siguiendo exactamente [plantilla-wiki.md](./references/plantilla-wiki.md) (secciones **1. Valores de prueba**, **2. Combinarlos**, **3. Escribir el test** con tabla de trazabilidad y resumen de dobles sin pegar archivos enteros, y **4. Informes** con tablas de Surefire, JaCoCo, defectos y rutas HTML), listo para copiar y pegar en la página **«Informes de pruebas»** de la Wiki.
