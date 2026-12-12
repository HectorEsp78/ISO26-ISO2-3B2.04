# CU16 Generar informes operativos · Diseño

**RF16 · Iteración 17 · Issues #177 (padre), #178 (servidor), #179 (cliente) · Responsable: Héctor Espinosa Navarro**
Versión 0.1 · 12/12/2026

Este documento enlaza el diseño de CU16 con la especificación (`docs/casos-de-uso/CU16/`), los diagramas (`docs/diagramas/CU16/`) y las decisiones DEC-125 a DEC-128, pendientes de aprobación.

## 1. Arquitectura en capas

| Capa | Módulo y paquete | Clases |
|---|---|---|
| Presentación | cliente · `presentacion` | `PantallaInformesOperativos`, `TareaInformesOperativos` |
| Lógica del cliente | cliente · `logica` | `GestorInformesOperativosCliente`, `ResultadoInformesOperativos`, `MensajesInformesOperativos`, `FormatosInformesOperativos` |
| Servicio de red | cliente · `servicio` | `ServicioInformesOperativos`, `ServicioInformesOperativosSocket`, `ServicioInformesOperativosEnMemoria`, `FabricaServicioInformesOperativos`, `ExcepcionServicioInformesOperativos` |
| Contrato compartido | comun · `dominio` y `protocolo` | `LineaOcupacion`, `LineaEsperas`, `DatosEspera`, `LineaCancelaciones`, `GrupoMotivo`, `ValidadorInformeOperativo`, `ProtocoloInformesOperativos` |
| Red del servidor | servidor · `red` | `OperacionesInformesOperativos` |
| Negocio | servidor · `informesoperativos` | `IInformeOperativoService`, `InformeOperativoService`, `CalculadoraInformes`, `InformeOperativoException` |
| Acceso a datos | servidor · `informesoperativos` | `IInformeOperativoDAO`, `InformeOperativoDAO` y los registros `DatoFranja`, `DatoCita`, `DatoEspera` y `DatoCancelacion` |

Los informes del análisis (`InformeOcupacion`, `InformeEsperas` e `InformeCancelaciones`) pasan a ser `LineaOcupacion`, `LineaEsperas` y `LineaCancelaciones`: cada objeto es una fila y el informe es la lista.

## 2. Reutilización y cambios en código existente

**Se reutiliza sin modificar:** `ICitaService.listarRecursos` y `listarTiposPrueba` y las operaciones `LISTAR_RECURSOS` y `LISTAR_TIPOS_PRUEBA` (CU13); los textos fijos de cancelación de CU01, CU08 y CU12; `Protocolo`, `ErrorCampo` y `FabricaConexiones`.

**Se modifica:**

| Archivo | Cambio |
|---|---|
| `Servidor.crear` | Crear el servicio de CU16 y registrar sus operaciones. |
| `AplicacionCliente` | Pestaña del rol administrativo y pantalla `informesoperativos`. |
| `cliente/pom.xml` | Añadir la pantalla al comentario de `radiodiagnostico.pantalla`. |
| `README.md` | Pestaña y pantalla nuevas. |

No hay tablas nuevas ni códigos de error nuevos.

## 3. Consultas

| Método del DAO | Tablas | Condición |
|---|---|---|
| `franjas` | `agenda` LEFT JOIN `franja_agenda` | `agenda.fecha` en el periodo. El LEFT JOIN conserva las agendas sin franjas. |
| `citasNoCanceladas` | `cita` | `inicio` en el periodo y estado distinto de `CANCELADA`. |
| `entradasEspera` | `lista_espera` JOIN `solicitud` | `fecha_entrada` en el periodo y, o bien `ASIGNADA`, o bien `EN_ESPERA` con la solicitud `PENDIENTE_DE_CITAR`. Una `ASIGNADA` sin fecha de resolución no se devuelve: no se puede calcular su espera. |
| `motivosCitas` | `cita` | `inicio` en el periodo, en cualquier estado. |

El periodo se traduce a `>= desde 00:00` y `< día siguiente a hasta 00:00`, como en CU03.

## 4. Trazabilidad

| Regla o criterio | Dónde | Casos de prueba |
|---|---|---|
| RN-02, RN-11 · CA-12 | `InformeOperativoDAO` (solo `SELECT`, sin datos personales) | CP-CU16-28, 29 |
| RN-03 · CA-03, CA-04 | `CalculadoraInformes.ocupacion` | CP-CU16-07, 08, 13 |
| RN-04 · CA-03, CA-04 | `CalculadoraInformes.ocupacion`, `InformeOperativoDAO.citasNoCanceladas` | CP-CU16-07, 09, 25 |
| RN-05 · CA-06 | `CalculadoraInformes.ocupacion` | CP-CU16-10, 11 |
| FA-05 · CA-05 | `LineaOcupacion.porcentaje` | CP-CU16-11, 12 |
| RN-06, RN-07 · CA-08 | `InformeOperativoDAO.entradasEspera` | CP-CU16-26, 27 |
| RN-08 · CA-07 | `CalculadoraInformes.esperas`, `DatosEspera.media` | CP-CU16-14 a 17 |
| RN-09 · CA-09 | `InformeOperativoDAO.motivosCitas` | CP-CU16-24, 25 |
| RN-10 · CA-09 | `CalculadoraInformes.cancelaciones` y `grupo` | CP-CU16-18 a 20 |
| FA-01, FA-02 · CA-01, CA-02 | `ValidadorInformeOperativo`, en el cliente y en el servidor | CP-CU16-01 a 06, 33 |
| FA-03, FA-04 · CA-10 | `InformeOperativoService` | CP-CU16-21 a 23 |
| FA-06 · CA-11 | `GestorInformesOperativosCliente` | CP-CU16-34 |
| FA-07 · CA-13 | `ProtocoloInformesOperativos`, `ServicioInformesOperativosSocket`, `GestorInformesOperativosCliente` | CP-CU16-30 a 32, 35 |

RN-01 (solo el personal administrativo) se cubre con la pestaña del rol administrativo, de forma provisional hasta CU23.

## 5. Casos de prueba

Técnicas: **CE** clases de equivalencia, **VL** valores límite, **CJ** conjetura de errores. En los casos de la calculadora, la agenda de ejemplo es del TAC 1 el 14/12/2026, con una franja `DISPONIBLE` de 08:00 a 10:00 (120 min).

| Id. | Clase | Técnica | Caso | Resultado esperado |
|---|---|---|---|---|
| CP-CU16-01 | `ValidadorInformeOperativo` | CE | 01/12/2026 a 31/12/2026 | Sin error |
| CP-CU16-02 | `ValidadorInformeOperativo` | CE | Falta `desde` | `CAMPO_OBLIGATORIO`, `desde` |
| CP-CU16-03 | `ValidadorInformeOperativo` | CE | Falta `hasta` | `CAMPO_OBLIGATORIO`, `hasta` |
| CP-CU16-04 | `ValidadorInformeOperativo` | CJ | Faltan las dos | `CAMPO_OBLIGATORIO`, `desde` (el primero) |
| CP-CU16-05 | `ValidadorInformeOperativo` | VL | `hasta` igual a `desde` | Sin error |
| CP-CU16-06 | `ValidadorInformeOperativo` | VL | `hasta` un día antes de `desde` | `CAMPO_NO_VALIDO`, `hasta` |
| CP-CU16-07 | `CalculadoraInformes` | CE | Una cita de 08:30 a 09:00 | 120 disponibles, 30 ocupados, 25 % |
| CP-CU16-08 | `CalculadoraInformes` | CE | Añadir una franja `BLOQUEADA` de 10:00 a 11:00 | Siguen siendo 120 disponibles |
| CP-CU16-09 | `CalculadoraInformes` | VL | Una cita de 08:00 a 10:00, la franja entera | 120 ocupados, 100 %, 0 fuera de agenda |
| CP-CU16-10 | `CalculadoraInformes` | VL | Una cita de 09:31 a 10:01 | 0 ocupados, 1 fuera de agenda |
| CP-CU16-11 | `CalculadoraInformes` | CE | Recurso sin agenda y con una cita | 0 agendas, sin porcentaje, 1 fuera de agenda |
| CP-CU16-12 | `CalculadoraInformes` | CE | Agenda con todas las franjas `BLOQUEADA` | 1 agenda, 0 disponibles, sin porcentaje |
| CP-CU16-13 | `CalculadoraInformes` | CJ | Dos recursos con citas a la misma hora | Cada cita cuenta solo en su recurso |
| CP-CU16-14 | `CalculadoraInformes` | CE | Dos entradas asignadas, de 2 y 5 días | 2 asignadas, media 3,5, máxima 5 |
| CP-CU16-15 | `CalculadoraInformes` | VL | Entrada asignada el mismo día | Espera de 0 días; cuenta en la media |
| CP-CU16-16 | `InformeOperativoService` | VL | Entrada a las 23:59 y resolución a las 00:01 del día siguiente | 1 día |
| CP-CU16-17 | `CalculadoraInformes` | CE | Una entrada en espera desde hace 9 días y otra asignada en 1 día | Los dos grupos por separado: 9 y 1 |
| CP-CU16-18 | `CalculadoraInformes` | CE | Un motivo de cada: CU01, CU08, CU12 y texto libre | 1 en cada `GrupoMotivo` |
| CP-CU16-19 | `CalculadoraInformes` | CJ | Motivo vacío o `null` | `OTROS` |
| CP-CU16-20 | `LineaCancelaciones` | CE | Total de 20 citas con 3 canceladas y 40 con 4 | 60 citas, 7 canceladas, 11,7 % |
| CP-CU16-21 | `InformeOperativoService` | CE | Recurso inexistente | `CAMPO_NO_VALIDO`, `idRecurso`; no consulta el DAO |
| CP-CU16-22 | `InformeOperativoService` | CE | Tipo de prueba inexistente | `CAMPO_NO_VALIDO`, `idTipoPrueba` |
| CP-CU16-23 | `InformeOperativoService` | CE | Filtro por un recurso / sin filtro | Solo ese recurso / todos |
| CP-CU16-24 | `InformeOperativoDAO` | VL | Citas a las 00:00 de `desde`, a las 23:59 de `hasta` y a las 00:00 del día siguiente | Entran las dos primeras |
| CP-CU16-25 | `InformeOperativoDAO` | CE | Una cita en cada estado | `citasNoCanceladas` devuelve 2; `motivosCitas`, 3 |
| CP-CU16-26 | `InformeOperativoDAO` | CE | Una entrada en cada estado | No devuelve la `RETIRADA` |
| CP-CU16-27 | `InformeOperativoDAO` | CJ | Entrada `EN_ESPERA` con la solicitud ya `CITADA` | No la devuelve |
| CP-CU16-28 | `InformeOperativoDAO` | CJ | Contar las filas de las tablas antes y después de los tres informes | No cambian |
| CP-CU16-29 | `OperacionesInformesOperativos` | CJ | Cita cancelada con un motivo libre que contiene un DNI | La respuesta no contiene el motivo ni el DNI |
| CP-CU16-30 | `ProtocoloInformesOperativos` | CE | Ida y vuelta de los tres informes, con 0, 1 y 2 líneas | Los mismos datos |
| CP-CU16-31 | `ProtocoloInformesOperativos` | CJ | Nombre con `;`; número de líneas que no cuadra | Se conserva; `IllegalArgumentException` |
| CP-CU16-32 | `ServicioInformesOperativosSocket` | CE | Servidor apagado / respuesta mal formada | `SIN_CONEXION` / `RESPUESTA_NO_VALIDA` |
| CP-CU16-33 | `GestorInformesOperativosCliente` | CE | Fecha `31/02/2026` | Error en el campo, sin llamar al servicio |
| CP-CU16-34 | `GestorInformesOperativosCliente` | CE | Esperas o cancelaciones sin datos | Correcto, con el mensaje «No hay datos en el periodo» |
| CP-CU16-35 | `GestorInformesOperativosCliente` | CE | El servicio falla con `SIN_CONEXION` | Resultado sin conexión, con su mensaje |
| CP-CU16-36 | `InformeOperativoService` | CE | `hasta` anterior a `desde` | `CAMPO_NO_VALIDO`, `hasta`; no consulta el DAO |
| CP-CU16-37 | `InformeOperativoService` | CE | Filtro por tipo de prueba en esperas y cancelaciones | Solo ese tipo; la espera llega hasta el día actual |
| CP-CU16-38 | `InformeOperativoDAO` | CJ | Entrada `ASIGNADA` sin fecha de resolución | No la devuelve |
| CP-CU16-39 | `InformeOperativoDAO` | VL | Agenda `CERRADA` el primer día, agenda sin franjas el último y otra el día siguiente | Entran las dos primeras |
| CP-CU16-40 | `InformeOperativoDAO` | CJ | Falla la base de datos | `ErrorPersistencia` |
| CP-CU16-41 | `OperacionesInformesOperativos` | CE | Petición correcta de ocupación con filtro | `OK` y los 6 campos del recurso |
| CP-CU16-42 | `OperacionesInformesOperativos` | CE | Informe de esperas sin datos | `OK;0` |
| CP-CU16-43 | `OperacionesInformesOperativos` | CE | Fecha vacía | `CAMPO_OBLIGATORIO` con el campo |
| CP-CU16-44 | `OperacionesInformesOperativos` | CE | Fecha con formato `dd/mm/aaaa` | `CAMPO_NO_VALIDO` con el campo |
| CP-CU16-45 | `OperacionesInformesOperativos` | CE | Filtro que no es un número | `CAMPO_NO_VALIDO` con el campo |
| CP-CU16-46 | `OperacionesInformesOperativos` | CE | Petición con 2 argumentos | `PETICION_NO_VALIDA` |
| CP-CU16-47 | `InformeOperativoDAO` | CE | Filas de dos recursos y dos tipos de prueba, con filtro | Cada consulta devuelve solo las del filtro |
| CP-CU16-48 | `LineaCancelaciones` | VL | Total sin ninguna línea | 0 citas, sin porcentaje |
| CP-CU16-49 | `LineaOcupacion` | CE | 90 minutos ocupados de 120 | 75 % |
| CP-CU16-50 | `LineaOcupacion` | VL | 0 minutos disponibles | Sin porcentaje |
| CP-CU16-51 | `DatosEspera` | CE | 2 entradas con 7 días en total | Media 3,5 |
| CP-CU16-52 | `DatosEspera` | VL | 0 entradas | Sin media |
| CP-CU16-53 | `ProtocoloInformesOperativos` | CE | Petición con filtro / sin filtro | El filtro / el último campo vacío |
| CP-CU16-54 | `ProtocoloInformesOperativos` | CE | Respuesta de cada informe | Campos en el orden de la DEC-127 |
| CP-CU16-55 | `ProtocoloInformesOperativos` | CJ | Sin campos / número negativo / prioridad que no existe | `IllegalArgumentException` |

Las pruebas del DAO usan H2 en memoria con `01_esquema.sql` (DEC-093). La pantalla se prueba a mano, en modo memoria y contra el servidor (DEC-060).
