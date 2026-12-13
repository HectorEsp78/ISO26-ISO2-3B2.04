# CU21 Generar estadísticas globales · Diseño

**RF21 · Iteración 18 · Issues #197, #198 (servidor) y #199 (cliente) · Responsable: Carla Dacuña Fernández**
Versión 0.1 · 13/12/2026

Este documento enlaza el diseño de CU21 con la especificación (`docs/casos-de-uso/CU21/`), los diagramas (`docs/diagramas/CU21/`) y las decisiones DEC-133 a DEC-136, pendientes de aprobación. CU21 generaliza CU11: aplica sus mismas reglas de cálculo a todas las solicitudes, así que el diseño reutiliza todo lo que puede de CU11 y solo añade lo que CU11 no tiene.

## 1. Arquitectura en capas

| Capa | Módulo y paquete | Clases (nuevas en negrita) |
|---|---|---|
| Presentación | cliente · `presentacion` | **`PantallaEstadisticasGlobales`** (+ FXML); `TareaEstadisticas` (CU11) |
| Lógica del cliente | cliente · `logica` | **`GestorEstadisticasGlobalesCliente`**; `ResultadoEstadisticas`, `MensajesEstadisticas`, `FormatosEstadisticas` (CU11) |
| Servicio de red | cliente · `servicio` | **`ServicioEstadisticasGlobales`**, **`ServicioEstadisticasGlobalesSocket`**, **`ServicioEstadisticasGlobalesEnMemoria`**; `FabricaServicioEstadisticas` y `ExcepcionServicioEstadisticas` (CU11) |
| Contrato compartido | comun · `dominio` y `protocolo` | **`LineaUsoMedico`**, **`ProtocoloEstadisticasGlobales`**; `LineaSolicitudesMedico`, `LineaEsperasMedico`, `LineaUsoRecurso`, `ProtocoloEstadisticas` (CU11) y `ValidadorInformeOperativo` (CU16) |
| Red del servidor | servidor · `red` | **`OperacionesEstadisticasGlobales`**; `OperacionesEstadisticas` (CU11) |
| Negocio | servidor · `estadisticasglobales` | **`IEstadisticasGlobalesService`**, **`EstadisticasGlobalesService`**; `CalculadoraEstadisticas` y `EstadisticasException` (CU11) |
| Acceso a datos | servidor · `estadisticasglobales` | **`IUsoMedicosDAO`**, **`UsoMedicosDAO`**; `IEstadisticasDAO` y `EstadisticasDAO` (CU11) |

## 2. Interfaces y datos de `comun`

```java
// servidor · estadisticasglobales (todas devuelven datos ya agregados, sin DNI)
public interface IEstadisticasGlobalesService {
    List<LineaSolicitudesMedico> solicitudes(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
    List<LineaEsperasMedico> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
    List<LineaUsoRecurso> recursos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
    List<LineaUsoMedico> medicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
}

// servidor · estadisticasglobales
public interface IUsoMedicosDAO {
    List<LineaUsoMedico> usoMedicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
}

// comun · dominio (el único dato nuevo)
public record LineaUsoMedico(String idMedico, int pendientes, int citadas, int realizadas, int canceladas) {
    int total();
    OptionalDouble adherencia();                       // delega en LineaSolicitudesMedico (RN-05, RN-08)
    static LineaUsoMedico total(List<LineaUsoMedico> lineas);
}
```

`ProtocoloEstadisticasGlobales` define cuatro operaciones y tres argumentos (`desde`, `hasta`, `idTipoPrueba`, este último vacío si no hay filtro). Las respuestas de las tres primeras son las de CU11, y la de `ESTADISTICAS_GLOBALES_MEDICOS` lleva cinco campos por línea: `idMedico;pendientes;citadas;realizadas;canceladas`.

## 3. Reutilización y cambios en código existente

**Se reutiliza sin modificar:**

| Elemento | De | Para qué |
|---|---|---|
| `CalculadoraEstadisticas` (`solicitudes`, `esperas`, `recursos`) | CU11 | Las reglas de cálculo, iguales para todos (RN-08) |
| `DatoSolicitudMedico`, `EstadisticasException` | CU11 | Fila de lectura y error del servicio |
| `LineaSolicitudesMedico`, `LineaEsperasMedico`, `LineaUsoRecurso`, `DatosEspera` | CU11 y CU16 | Resultados de las tres primeras estadísticas |
| `ProtocoloEstadisticas` (respuestas y lectores) | CU11 | Codificar y leer esas tres respuestas |
| `ValidadorInformeOperativo.validarPeriodo` | CU16 | Validar el periodo, en cliente y servidor |
| `ICitaService.listarTiposPrueba` y `listarRecursos`; operación `LISTAR_TIPOS_PRUEBA` | CU13 | Catálogos del filtro y de los recursos |
| `ResultadoEstadisticas`, `MensajesEstadisticas`, `FormatosEstadisticas`, `ExcepcionServicioEstadisticas`, `TareaEstadisticas` | CU11 | Resultado, mensajes, fechas y tarea de la pantalla |
| `ServicioEstadisticasEnMemoria.conDatosDeEjemplo` | CU11 | Datos de ejemplo del modo sin servidor |
| `Protocolo`, `Respuesta`, `ErrorCampo`, `FabricaConexiones`, `ManejadorPeticiones` | CU12 | Formato de mensajes, errores y conexión |

**Se modifica (cambios mínimos, sin cambiar el comportamiento de CU11):**

| Archivo | Cambio |
|---|---|
| `EstadisticasDAO` e `IEstadisticasDAO` | El filtro del médico pasa a ser opcional: con `idMedico == null` se leen las solicitudes de todos. CU11 sigue pasando siempre un médico (RN-01) |
| `OperacionesEstadisticas` | Los métodos que leen la fecha y el tipo de prueba pasan de `private` a visibilidad de paquete |
| `ServicioEstadisticasSocket` | El método `pedir` pasa de `private` a visibilidad de paquete |
| `GestorEstadisticasCliente` | El método estático `llamar` pasa de `private` a visibilidad de paquete |
| `MensajesEstadisticas` | Una constante nueva con la ayuda del uso por médico |
| `FabricaServicioEstadisticas` | Método nuevo `crearGlobales`, con la misma configuración (modo, host y puerto) |
| `Servidor.crear` | Crear el servicio de CU21 y registrar sus operaciones |
| `AplicacionCliente` | Rol provisional `administrador` con una pestaña «Estadísticas globales (CU21)» y la pantalla `estadisticasglobales` |
| `README.md` | Rol y pantalla nuevos |

**Es nuevo** (todo lo que CU11 no tiene): `LineaUsoMedico`, `ProtocoloEstadisticasGlobales`, `IEstadisticasGlobalesService` y su servicio, `IUsoMedicosDAO` y su DAO, `OperacionesEstadisticasGlobales`, `ServicioEstadisticasGlobales` con sus dos implementaciones, `GestorEstadisticasGlobalesCliente` y la pantalla. No hay tablas nuevas ni códigos de error nuevos.

## 4. Cómo cumple los principios SOLID

| Principio | Decisión que justifica |
|---|---|
| **S** · Responsabilidad única | El servicio decide qué se calcula; las cuentas están en `CalculadoraEstadisticas`; la lectura, en los DAO; el protocolo, en `ProtocoloEstadisticasGlobales`; la pantalla solo muestra. Cada clase nueva tiene una sola razón para cambiar |
| **O** · Abierto/cerrado | CU21 extiende CU11 sin reescribirlo: reutiliza `CalculadoraEstadisticas` tal cual y añade un servicio nuevo. El único cambio en CU11 es un filtro opcional que no altera su resultado |
| **L** · Sustitución de Liskov | `ServicioEstadisticasGlobalesSocket` y `ServicioEstadisticasGlobalesEnMemoria` se pueden cambiar sin que el gestor lo note. No se hereda de `ServicioEstadisticasSocket` (se delega), para no hacer pasar un servicio global por uno de médico |
| **I** · Segregación de interfaces | `IEstadisticasGlobalesService` (del administrador, sin médico) está separada de `IEstadisticasService` (del médico). El DAO de uso por médico es otra interfaz: quien solo lee solicitudes no depende de él |
| **D** · Inversión de dependencias | `EstadisticasGlobalesService` solo conoce interfaces (`IEstadisticasDAO`, `IUsoMedicosDAO`, `ICitaService`) y un `Clock`, que se sustituyen por dobles en las pruebas. El gestor del cliente depende de `ServicioEstadisticasGlobales`, no de los sockets |

## 5. Consultas

**Estadísticas 6.1 a 6.3:** `EstadisticasDAO.solicitudes(null, desde, hasta, idTipoPrueba)` ejecuta la consulta de CU11 sin la condición `s.id_medico = ?`:

```sql
SELECT s.id_tipo_prueba, s.prioridad, s.estado, s.fecha_solicitud,
       c.inicio, c.id_recurso, c.duracion_minutos, p.fecha_hora_realizacion
FROM solicitud s
LEFT JOIN cita c ON c.id = s.id_cita AND c.estado <> 'CANCELADA'
LEFT JOIN prueba p ON p.id_solicitud = s.id AND p.estado = 'REALIZADA'
WHERE s.fecha_solicitud >= ? AND s.fecha_solicitud < ?
  [AND s.id_tipo_prueba = ?]
```

**Uso por médico (6.4):** `UsoMedicosDAO.usoMedicos(desde, hasta, idTipoPrueba)` cuenta en la base de datos, sin traer las filas:

```sql
SELECT s.id_medico, s.estado, COUNT(*)
FROM solicitud s
WHERE s.fecha_solicitud >= ? AND s.fecha_solicitud < ?
  [AND s.id_tipo_prueba = ?]
GROUP BY s.id_medico, s.estado
ORDER BY s.id_medico
```

El periodo se traduce a `>= desde 00:00` y `< día siguiente a hasta 00:00`, como en CU11. El servicio agrupa las filas por médico en una `LineaUsoMedico`. Ninguna consulta pide el DNI ni el nombre del paciente.

## 6. Trazabilidad

| Regla o criterio | Dónde | Casos de prueba |
|---|---|---|
| RN-01 · CA-08 | `EstadisticasGlobalesService` y `OperacionesEstadisticasGlobales` solo exponen datos agregados; el rol lo da `AplicacionCliente` | CP-CU21-36 y prueba manual del rol |
| RN-02 · CA-01 | `EstadisticasDAO` (sin filtro de médico, periodo por fecha de solicitud) | CP-CU21-14, 21 a 23 |
| RN-03 · CA-03 | `CalculadoraEstadisticas.esperas` | CP-CU21-15 |
| RN-04 · CA-04 | `CalculadoraEstadisticas.recursos` | CP-CU21-16 |
| RN-05 · CA-02 | `LineaSolicitudesMedico.adherencia`, `LineaUsoMedico.adherencia` | CP-CU21-01 a 05, 17 |
| RN-06 · CA-05 | `UsoMedicosDAO`, `EstadisticasGlobalesService.medicos` | CP-CU21-17, 24 a 26 |
| RN-07 · CA-08 | `UsoMedicosDAO` y `EstadisticasDAO` (solo `SELECT`, sin DNI) | CP-CU21-27, 36 |
| RN-08 · CA-07 | `CalculadoraEstadisticas` compartida; `LineaUsoMedico` delega en `LineaSolicitudesMedico` | CP-CU21-03, 20 |
| CA-06 | `EstadisticasGlobalesService`, `EstadisticasDAO`, `UsoMedicosDAO` | CP-CU21-18, 25 |
| FA-01, FA-02 · CA-09 | `ValidadorInformeOperativo.validarPeriodo`, en el cliente y en el servidor | CP-CU21-11, 12, 32 a 34, 47, 48 |
| FA-03 · CA-09 | `EstadisticasGlobalesService.comprobar` | CP-CU21-13, 35, 52 |
| FA-04, FA-05 · CA-10 | `GestorEstadisticasGlobalesCliente` | CP-CU21-19, 29, 51 |
| FA-07 · CA-11, CA-12 | `ProtocoloEstadisticasGlobales`, `ServicioEstadisticasGlobalesSocket`, `GestorEstadisticasGlobalesCliente` | CP-CU21-06 a 10, 37 a 40, 53 |

## 7. Casos de prueba

Pruebas unitarias del autor (JUnit). Las de los DAO usan H2 en memoria con `01_esquema.sql` (DEC-093). La pantalla se prueba a mano, en modo memoria y contra el servidor (DEC-060). Las pruebas del caso de uso (DEC-052) las hace otra persona.

| Id. | Clase de prueba | Caso y resultado esperado |
|---|---|---|
| CP-CU21-01 | `LineaUsoMedicoTest` | 3 realizadas y 1 cancelada → 4 terminadas y 75 % de adherencia |
| CP-CU21-02 | `LineaUsoMedicoTest` | ninguna realizada ni cancelada → sin adherencia |
| CP-CU21-03 | `LineaUsoMedicoTest` | con los mismos recuentos, la adherencia coincide con la de `LineaSolicitudesMedico` (RN-08) |
| CP-CU21-04 | `LineaUsoMedicoTest` | la línea «Total» suma cada estado de todas las líneas |
| CP-CU21-05 | `LineaUsoMedicoTest` | «Total» de una lista vacía → todo a 0 y sin adherencia |
| CP-CU21-06 | `ProtocoloEstadisticasGlobalesTest` | petición con tipo de prueba: `desde;hasta;tipo` |
| CP-CU21-07 | `ProtocoloEstadisticasGlobalesTest` | petición sin tipo de prueba: último campo vacío |
| CP-CU21-08 | `ProtocoloEstadisticasGlobalesTest` | ida y vuelta del uso por médico con 0, 1 y 2 líneas |
| CP-CU21-09 | `ProtocoloEstadisticasGlobalesTest` | un identificador de médico con «;» se conserva |
| CP-CU21-10 | `ProtocoloEstadisticasGlobalesTest` | el número de líneas no cuadra con los campos, o un número es negativo → IllegalArgumentException |
| CP-CU21-11 | `EstadisticasGlobalesServiceTest` | «hasta» anterior a «desde» → CAMPO_NO_VALIDO en hasta, sin consultar los datos |
| CP-CU21-12 | `EstadisticasGlobalesServiceTest` | falta «desde» → CAMPO_OBLIGATORIO en desde, sin consultar los datos |
| CP-CU21-13 | `EstadisticasGlobalesServiceTest` | tipo de prueba inexistente → CAMPO_NO_VALIDO en idTipoPrueba, sin consultar los datos |
| CP-CU21-14 | `EstadisticasGlobalesServiceTest` | solicitudes de dos médicos del mismo tipo → una sola línea con la suma (CA-01) |
| CP-CU21-15 | `EstadisticasGlobalesServiceTest` | la espera de las solicitudes sin cita llega hasta hoy (reloj del servidor) |
| CP-CU21-16 | `EstadisticasGlobalesServiceTest` | citas de los dos médicos en el mismo recurso → una línea con la suma de citas y minutos |
| CP-CU21-17 | `EstadisticasGlobalesServiceTest` | uso por médico → una línea por médico, ordenada por identificador, con su adherencia |
| CP-CU21-18 | `EstadisticasGlobalesServiceTest` | filtro por tipo de prueba en las cuatro estadísticas → solo ese tipo |
| CP-CU21-19 | `EstadisticasGlobalesServiceTest` | sin solicitudes en el periodo → las cuatro listas vacías |
| CP-CU21-20 | `EstadisticasGlobalesServiceTest` | el total global coincide con la suma de lo que `EstadisticasService` (CU11) da a cada médico (CA-07) |
| CP-CU21-21 | `EstadisticasDAOGlobalTest` | con `idMedico` nulo se leen las solicitudes de todos los médicos |
| CP-CU21-22 | `EstadisticasDAOGlobalTest` | con un médico se sigue leyendo solo el suyo (CU11 no cambia) |
| CP-CU21-23 | `EstadisticasDAOGlobalTest` | entran las solicitudes desde las 00:00 de «desde» hasta las 23:59 de «hasta» |
| CP-CU21-24 | `UsoMedicosDAOTest` | cuenta por médico y por estado, ordenado por médico |
| CP-CU21-25 | `UsoMedicosDAOTest` | con filtro solo cuenta las solicitudes de ese tipo de prueba |
| CP-CU21-26 | `UsoMedicosDAOTest` | el periodo incluye el día completo de «desde» y de «hasta» |
| CP-CU21-27 | `UsoMedicosDAOTest` | la consulta no cambia ninguna tabla (solo SELECT) |
| CP-CU21-28 | `UsoMedicosDAOTest` | si falla la base de datos se lanza ErrorPersistencia |
| CP-CU21-29 | `UsoMedicosDAOTest` | sin solicitudes en el periodo → lista vacía |
| CP-CU21-30 | `OperacionesEstadisticasGlobalesTest` | petición correcta de las cuatro operaciones → OK y sus campos |
| CP-CU21-31 | `OperacionesEstadisticasGlobalesTest` | petición con 4 argumentos → error de argumentos |
| CP-CU21-32 | `OperacionesEstadisticasGlobalesTest` | fecha vacía → CAMPO_OBLIGATORIO con el campo |
| CP-CU21-33 | `OperacionesEstadisticasGlobalesTest` | fecha con formato dd/mm/aaaa → CAMPO_NO_VALIDO con el campo |
| CP-CU21-34 | `OperacionesEstadisticasGlobalesTest` | «hasta» anterior a «desde» → CAMPO_NO_VALIDO en hasta |
| CP-CU21-35 | `OperacionesEstadisticasGlobalesTest` | tipo de prueba que no es un número → CAMPO_NO_VALIDO en idTipoPrueba |
| CP-CU21-36 | `OperacionesEstadisticasGlobalesTest` | la respuesta no lleva el DNI del paciente |
| CP-CU21-37 | `ServicioEstadisticasGlobalesSocketTest` | envía la petición de cada una de las cuatro estadísticas y lee las líneas |
| CP-CU21-38 | `ServicioEstadisticasGlobalesSocketTest` | tipos de prueba del filtro con LISTAR_TIPOS_PRUEBA de CU13 |
| CP-CU21-39 | `ServicioEstadisticasGlobalesSocketTest` | error del servidor → excepción con el código y el campo |
| CP-CU21-40 | `ServicioEstadisticasGlobalesSocketTest` | servidor apagado, sin respuesta o con respuesta mal formada → SIN_CONEXION / RESPUESTA_NO_VALIDA |
| CP-CU21-41 | `ServicioEstadisticasGlobalesEnMemoriaTest` | todo diciembre → suma los datos de ejemplo de cada tipo de prueba |
| CP-CU21-42 | `ServicioEstadisticasGlobalesEnMemoriaTest` | solo el 9/12 y filtro por tipo → solo esa muestra |
| CP-CU21-43 | `ServicioEstadisticasGlobalesEnMemoriaTest` | uso por médico → una línea por médico de ejemplo |
| CP-CU21-44 | `ServicioEstadisticasGlobalesEnMemoriaTest` | tipo inexistente o periodo invertido → error de campo |
| CP-CU21-45 | `FabricaServicioEstadisticasTest` | `crearGlobales` en modo memoria → servicio de ejemplo |
| CP-CU21-46 | `FabricaServicioEstadisticasTest` | `crearGlobales` sin propiedades → socket a localhost:5050; modo desconocido o puerto no válido → IllegalArgumentException |
| CP-CU21-47 | `GestorEstadisticasGlobalesClienteTest` | «Desde» 31/02/2026 → error en el campo, sin llamar al servicio |
| CP-CU21-48 | `GestorEstadisticasGlobalesClienteTest` | «Hasta» mal escrita, vacía o anterior a «Desde» → error en el campo, sin llamar al servicio |
| CP-CU21-49 | `GestorEstadisticasGlobalesClienteTest` | solicitudes con datos → líneas, «Total» al final y aviso de la adherencia |
| CP-CU21-50 | `GestorEstadisticasGlobalesClienteTest` | uso por médico con datos → líneas, «Total» al final y su aviso |
| CP-CU21-51 | `GestorEstadisticasGlobalesClienteTest` | periodo sin solicitudes → correcto, sin «Total» y con el mensaje de que no hay datos |
| CP-CU21-52 | `GestorEstadisticasGlobalesClienteTest` | tipo de prueba inexistente → error en el campo «Tipo de prueba» |
| CP-CU21-53 | `GestorEstadisticasGlobalesClienteTest` | el servicio falla con SIN_CONEXION → resultado sin conexión, con su mensaje |
| CP-CU21-54 | `GestorEstadisticasGlobalesClienteTest` | error que no es de campo → mensaje general y ningún campo marcado |
| CP-CU21-55 | `GestorEstadisticasGlobalesClienteTest` | esperas y recursos con datos → sus mensajes de ayuda |
| CP-CU21-56 | `MensajesYFormatosEstadisticasTest` | la ayuda del uso por médico y los mensajes de CU11 no cambian |
