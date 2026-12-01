# Plantilla para la página «Informes de pruebas» de la Wiki

Usa esta estructura exacta tanto para presentar los **Pasos 1 y 2** en la revisión previa como para entregar el **bloque Markdown completo (Pasos 1 a 4)** tras ejecutar Maven.

---

```markdown
# Informe de pruebas — CUxx: <Nombre del Caso de Uso>

- **Caso de uso:** CUxx — <Nombre>
- **Módulos probados:** `comun` / `servidor` / `cliente` *(indicar los aplicables)*
- **Criterio de diseño:** Clases de Equivalencia + Valores Límite (AVL) + Combinación **Each Use** (con aislamiento de clases inválidas)
- **Herramientas:** JUnit 6 · Maven Surefire · JaCoCo (umbral de ramas ≥ 75 %, `DEC-033` / `DEC-060`)
- **Fecha:** YYYY-MM-DD

---

## 1. Valores de prueba

### 1.1 Alcance y fuentes consultadas
- Especificación: `docs/casos-de-uso/CUxx/...`
- Decisiones aplicables: `DEC-xxx`, `DEC-033`, `DEC-052`, `DEC-060`
- Clases bajo prueba: `<lista de clases>`

### 1.2 Variables, precondiciones, clases de equivalencia y valores límite

*(Repetir subsección por cada operación/flujo relevante si el CU tiene varias operaciones diferenciadas)*

#### Operación: `<nombreOperacion>`

| Variable / Precondición | Clases válidas (`CEV`) | Valores límite válidos (`AVL-V`) | Clases inválidas (`CEI`) | Valores límite inválidos (`AVL-I`) |
| :--- | :--- | :--- | :--- | :--- |
| `<param1>` | `CEV-1`: ... | `AVL-V1`: ... | `CEI-1`: ... | `AVL-I1`: ... |
| `<precondición>` | `CEV-2`: ... | — | `CEI-2`: ... | — |

### 1.3 Reglas de negocio y flujos alternativos / excepción cubiertos
- **RN-01:** ...
- **FA-01 / FE-01:** ...

---

## 2. Combinarlos

Se aplica el criterio **Each Use** mínimo sobre las clases y límites válidos, y **aislamiento individual** de cada clase/límite inválido y regla de negocio combinándolos con valores válidos nominales en el resto de parámetros.

### 2.1 Casos de prueba válidos (Each Use)

| ID | Operación / Clase | Precondición / Estado | Valores de entrada | Clases / Límites cubiertos | Resultado esperado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `CP-CUxx-01` | `Clase.metodo` | ... | ... | `CEV-1`, `CEV-2` | ... |

### 2.2 Casos de prueba inválidos y de excepción (aislados)

| ID | Operación / Clase | Precondición / Estado | Valores de entrada | Clase / Límite / RN probado | Resultado esperado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `CP-CUxx-02` | `Clase.metodo` | ... | ... | `CEI-1` | ... |

*(Si en el Paso 4 se añadieron casos de caja blanca aprobados para alcanzar ≥ 75 % de ramas, incluir aquí la subsección `### 2.3 Casos adicionales de caja blanca (cobertura de ramas)` con el mismo formato de tabla).*

---

## 3. Escribir el test

### 3.1 Trazabilidad entre casos de prueba y tests JUnit 6

| ID Caso | Módulo | Clase de test | Método JUnit 6 | Archivo en repositorio |
| :--- | :--- | :--- | :--- | :--- |
| `CP-CUxx-01` | `comun` | `EjemploTest` | `metodoPrueba()` | [`EjemploTest.java`](comun/src/test/java/.../EjemploTest.java) |

### 3.2 Dobles de prueba, fixtures y notas de implementación
- **Dobles / Stubs propios:** `<descripción de stubs/fakes implementados en Java puro sin dependencias externas>`
- **Fixtures y determinismo:** `<p. ej. Clock.fixed(...), datos nominales reutilizables>`
- **Exclusiones:** Capa `es.uclm.esi.iso2.cliente.presentacion` excluida del cálculo de cobertura (`DEC-060`).

---

## 4. Informes

### 4.1 Comandos ejecutados
```bash
mvn verify
mvn surefire-report:report-only
```

### 4.2 Resultados de ejecución (Maven Surefire)

| Módulo | Clase de test | Ejecutados | Pasados | Fallidos | Errores | Omitidos | Tiempo (s) |
| :--- | :--- | ---: | ---: | ---: | ---: | ---: | ---: |
| `comun` | `EjemploTest` | 0 | 0 | 0 | 0 | 0 | 0.000 |
| **Total** | — | **0** | **0** | **0** | **0** | **0** | **0.000** |

### 4.3 Cobertura de código (JaCoCo)

Umbral mínimo exigido: **≥ 75 % de cobertura de ramas (`BRANCH`)** por módulo (`DEC-033`, `DEC-060`).

| Módulo | Paquete / Clase | Ramas cubiertas | % Ramas | % Líneas | % Instrucciones | Estado (≥ 75 %) |
| :--- | :--- | ---: | ---: | ---: | ---: | :---: |
| `comun` | `...` | `0 / 0` | `0.0 %` | `0.0 %` | `0.0 %` | ✅ / ❌ |
| **Resumen módulo** | **`comun`** | **`0 / 0`** | **`0.0 %`** | **`0.0 %`** | **`0.0 %`** | ✅ / ❌ |

### 4.4 Defectos / No conformidades detectadas
- *(Ninguno detectado — todos los casos aprobados pasaron en verde / o listar cada defecto con `CP-CUxx-nn`, esperado vs obtenido, archivo:línea y estado de resolución).*

### 4.5 Rutas a los informes HTML generados
- **Surefire:** `<modulo>/target/site/surefire.html` *(o `surefire-report.html`)*
- **JaCoCo:** `<modulo>/target/site/jacoco/index.html`
```

---

## Cómo extraer los datos reales de Maven

### Surefire (`<modulo>/target/surefire-reports/TEST-*.xml`)
Cada XML tiene en el elemento raíz `<testsuite>` los atributos:
- `name`, `tests`, `failures`, `errors`, `skipped`, `time`
- `pasados = tests - failures - errors - skipped`

### JaCoCo (`<modulo>/target/site/jacoco/jacoco.csv`)
Columnas relevantes del CSV:
- `GROUP, PACKAGE, CLASS, INSTRUCTION_MISSED, INSTRUCTION_COVERED, BRANCH_MISSED, BRANCH_COVERED, LINE_MISSED, LINE_COVERED`
- Fórmulas:
  - `% Ramas = BRANCH_COVERED / (BRANCH_COVERED + BRANCH_MISSED) * 100` (si el denominador es 0, indicar `N/A (0 ramas)`)
  - `% Líneas = LINE_COVERED / (LINE_COVERED + LINE_MISSED) * 100`
  - `% Instrucciones = INSTRUCTION_COVERED / (INSTRUCTION_COVERED + INSTRUCTION_MISSED) * 100`
