# Metodología de Testing (`pruebas-cu`)

Referencia rápida de conceptos y criterios para los Pasos 1, 2, 3 y 4 de la skill `pruebas-cu`.

---

## 1. Conceptos del Paso 1 (Valores de prueba)

### 1.1 Variables, entradas y precondiciones
Identifica para cada operación del Caso de Uso:
- **Parámetros de entrada**: todos los campos/argumentos que recibe el método o mensaje de protocolo.
- **Precondiciones / Estado del sistema**: estado previo necesario que cambia el resultado (p. ej. entidad existente vs inexistente, estado `ACTIVO` vs `INACTIVO`, permisos del usuario/médico, duplicidad de clave única, fallo de comunicación/persistencia).

### 1.2 Partición en Clases de Equivalencia (CE)
Divide el dominio de cada variable o precondición en subconjuntos donde el sistema debe comportarse de forma equivalente:
- **Clases de equivalencia válidas (`CEV-n`)**: valores aceptados según especificación y `DECISIONS.md`.
- **Clases de equivalencia inválidas (`CEI-n`)**: valores que deben rechazarse o producir un error/excepción concreta (nulo, vacío/espacios, formato incorrecto, carácter prohibido, fuera de catálogo, estado no permitido).

### 1.3 Análisis de Valores Límite (AVL)
Para cada variable con rango numérico, longitud de cadena, fecha o cardinalidad, extrae los valores frontera:
- **Límites válidos (`AVL-Vn`)**: mínimo permitido, máximo permitido (y, si aplica, mínimo+1 / máximo-1 cuando aporta valor).
- **Límites inválidos (`AVL-In`)**: mínimo - 1, máximo + 1, fecha futura/pasada inmediatamente fuera de rango, tamaño 0 o negativo.

### 1.4 Reglas de negocio y flujos alternativos (`RN-*`)
Recoge explícitamente las reglas de negocio del CU (p. ej. no permitir cita sin paciente activo, no duplicar prueba por solicitud, solo el médico asignado puede operar) como condiciones de prueba trazables al documento del CU.

---

## 2. Combinación en el Paso 2: Each Use con aislamiento de inválidas

### Regla para clases válidas (Each Use / Each Choice)
- Sea $V_i$ el conjunto de clases válidas (`CEV`) y valores límite válidos (`AVL-V`) de la variable $i$.
- El número mínimo de casos válidos es:
  $$\max_i |V_i|$$
- En cada fila válida se asigna un valor de cada variable de modo que **todo elemento de $V_i$ aparezca al menos una vez**. Cuando una variable tiene menos valores que $\max_i |V_i|$, se rellena el resto de filas con un valor válido representativo (preferiblemente el valor base nominal).

### Regla para clases inválidas (aislamiento)
- **No mezcles múltiples clases inválidas en un mismo caso** dentro de la matriz Each Use (evita el enmascaramiento de errores cuando una validación se detiene en el primer fallo).
- Por cada clase inválida (`CEI`), límite inválido (`AVL-I`) o violación de precondición/regla de negocio:
  - Crea **un caso de prueba propio** poniendo ese valor inválido en su variable correspondiente y **valores válidos nominales en todas las demás variables**.
- **Excepción complementaria**: si una operación está diseñada explícitamente para devolver una lista acumulada de varios errores simultáneos (como `ValidadorPaciente.validar`), puede añadirse un caso adicional específico que verifique esa acumulación/orden.

### Ejemplo resumido (ilustrativo)
Supongamos una operación `registrar(nombre, edad)`:
- `nombre`: `CEV-1` (texto válido), `AVL-V1` (long = 1), `AVL-V2` (long = 50), `CEI-1` (vacío), `AVL-I1` (long = 51)
- `edad`: `CEV-2` (entero en [0, 120]), `AVL-V3` (0), `AVL-V4` (120), `AVL-I2` (-1), `AVL-I3` (121)

Casos válidos (Each Use mínimo = `max(3, 3) = 3`):
- `CP-CUxx-01`: `nombre = "Ana"` (`CEV-1`), `edad = 30` (`CEV-2`) → OK
- `CP-CUxx-02`: `nombre = "A"` (`AVL-V1`), `edad = 0` (`AVL-V3`) → OK
- `CP-CUxx-03`: `nombre = "a"*50` (`AVL-V2`), `edad = 120` (`AVL-V4`) → OK

Casos inválidos (aislados con el otro parámetro válido):
- `CP-CUxx-04`: `nombre = ""` (`CEI-1`), `edad = 30` (`CEV-2`) → Error `CAMPO_OBLIGATORIO`
- `CP-CUxx-05`: `nombre = "a"*51` (`AVL-I1`), `edad = 30` (`CEV-2`) → Error `CAMPO_NO_VALIDO`
- `CP-CUxx-06`: `nombre = "Ana"` (`CEV-1`), `edad = -1` (`AVL-I2`) → Error `CAMPO_NO_VALIDO`
- `CP-CUxx-07`: `nombre = "Ana"` (`CEV-1`), `edad = 121` (`AVL-I3`) → Error `CAMPO_NO_VALIDO`

---

## 3. Convenciones de implementación JUnit 6 (Paso 3)

- **Paquete espejo**: si la clase bajo prueba está en `es.uclm.esi.iso2.comun.dominio.ValidadorX`, su test va en `comun/src/test/java/es/uclm/esi/iso2/comun/dominio/ValidadorXTest.java`.
- **Trazabilidad en tests individuales**:
  ```java
  @Test
  @DisplayName("CP-CU12-01: Alta de paciente con datos nominales válidos")
  void altaPacienteValido() { ... }
  ```
- **Trazabilidad en tests parametrizados**:
  ```java
  @ParameterizedTest(name = "{0}: {1}")
  @MethodSource("casosDniInvalido")
  @DisplayName("CP-CU12-04..07: Validación de DNI/NIE inválidos")
  void dniInvalido(String idCaso, String descripcion, String dni) { ... }
  ```
- **Dobles sin Mockito**: crea clases estáticas internas o stubs en el paquete de test implementando la interfaz del servicio/repositorio (p. ej. `private static class RepositorioStub implements IRepositorio`), registrando llamadas o configurando fallos controlados.
- **Determinismo**: inyecta `Clock.fixed(...)` para fechas/horas y usa puertos efímeros (`new ServerSocket(0)`) si pruebas sockets en local.

---

## 4. Refuerzo de caja blanca (solo si hace falta en Paso 4)

Si tras ejecutar `mvn verify` la cobertura de ramas (`BRANCH`) de JaCoCo en un módulo es `< 75 %` o quedan ramas de negocio relevantes sin cubrir:
1. Lee `target/site/jacoco/jacoco.csv` y calcula por clase:
   $$\text{Cobertura ramas} = \frac{\text{BRANCH\_COVERED}}{\text{BRANCH\_COVERED} + \text{BRANCH\_MISSED}} \times 100$$
2. Consulta `target/site/jacoco/jacoco.xml` (o el HTML) para localizar la línea y condición exacta sin cubrir (`mb > 0`).
3. Propón al usuario únicamente los casos adicionales necesarios (`CP-CUxx-nn`, marcados con técnica `Caja blanca - cobertura de ramas`) antes de implementarlos.
