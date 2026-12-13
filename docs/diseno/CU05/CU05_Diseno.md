# CU05 Consultar pruebas de seguimiento · Diseño

**RF05 · Iteración 14 · Issues #212 (padre), #214 (servidor) y #215 (cliente) · Responsable: Pablo Pardo Sánchez**
Versión 0.1 · 13/12/2026

Este documento enlaza el diseño de CU05 con la especificación (`docs/casos-de-uso/CU05/`), los diagramas (`docs/diagramas/CU05/`) y las decisiones DEC-143 a DEC-146, pendientes de aprobación.

## 1. Arquitectura en capas

| Capa | Módulo y paquete | Clases |
|---|---|---|
| Presentación | cliente · `presentacion` | `PantallaMisSeguimientos` (+ FXML), `TareaConsultaSeguimientos` |
| Lógica del cliente | cliente · `logica` | `GestorConsultaSeguimientosCliente`, `ResultadoConsultaSeguimientos`, `MensajesConsultaSeguimientos`, `FormatosConsultaSeguimientos` |
| Servicio de red | cliente · `servicio` | `IServicioConsultaSeguimientos`, `ServicioConsultaSeguimientosSocket`, `ServicioConsultaSeguimientosEnMemoria`, `FabricaServicioConsultaSeguimientos`, `ExcepcionServicioConsultaSeguimientos` |
| Contrato compartido | comun · `dominio` y `protocolo` | `SeguimientoPaciente`, `DetalleSeguimientoPaciente`, `RevisionSeguimiento`, `CitaProximaRevision`, `EstadoRevisionSeguimiento`, `ValidadorConsultaSeguimientos`, `ProtocoloConsultaSeguimientos` |
| Red del servidor | servidor · `red` | `OperacionesConsultaSeguimientos` |
| Negocio | servidor · `seguimientos` | `IConsultaSeguimientosService`, `ConsultaSeguimientosService`, `ConsultaSeguimientosException` |
| Acceso a datos | servidor · `seguimientos` | `IConsultaSeguimientosDAO`, `ConsultaSeguimientosDAO`, `DatosConsultaSeguimiento` |

## 2. Reutilización y cambios en código existente

**Se reutiliza sin modificar:**

- `ISeguimientoService.listarSeguimientosPaciente(dni)` (CU07), que ya devuelve los seguimientos del paciente.
- `IPacienteService.comprobar(dni)` (CU12), para validar que el paciente existe y está `ACTIVO`.
- `ICitaService.listarRecursos()` (CU13), para traducir `idRecurso` al nombre que se muestra.
- `ValidadorPaciente.validarDni` (CU12), `Paciente.normalizarDni`, `Protocolo`, `CodigoError`, `ErrorCampo` y `FabricaConexiones`.
- Los `record` de dominio `PrescripcionSeguimiento`, `CicloSeguimiento`, `Solicitud`, `Cita`, `Prueba`, `TipoPrueba` y `Paciente`.

**Se modifica:**

| Archivo | Cambio |
|---|---|
| `Servidor.crear` | Crear el servicio de CU05 y registrar `OperacionesConsultaSeguimientos`. |
| `AplicacionCliente` | Añadir `PANTALLA_MIS_SEGUIMIENTOS` y la pestaña «Mis seguimientos (CU05)» del rol paciente. |
| `cliente/pom.xml` | Añadir la pantalla al comentario de `-Dradiodiagnostico.pantalla` y pasar `-Dradiodiagnostico.paciente` a `javafx:run`. |
| `README.md` | Documentar la pestaña y la pantalla nuevas. |

No hay tablas nuevas ni códigos de error nuevos. No se modifica el código de CU07, CU06, CU13, CU10 ni CU12.

## 3. Semántica de la consulta

### 3.1. Revisión vigente

Por cada seguimiento se cargan sus ciclos y, para cada ciclo, la solicitud generada, su cita y su prueba. La **revisión vigente** es la del ciclo con mayor `numeroCiclo` cuya solicitud **no** esté `REALIZADA` ni `CANCELADA`.

- Si no hay revisión vigente y el seguimiento está `ACTIVO`, se usa `fechaProximaRevision` de CU07 y el estado es `NO_GENERADA`.
- Si el seguimiento está `FINALIZADO`, no hay revisión vigente y el estado es `FINALIZADO`.

La fecha que se muestra como **próxima revisión** es:

- la `fechaPrevista` de la revisión vigente, si existe;
- la `fechaProximaRevision` de CU07, si no existe revisión vigente.

Esto evita que una revisión ya generada y pendiente de cita quede oculta porque CU07 haya avanzado `fechaProximaRevision` a la siguiente. La ficha de requisitos debe alinearse con esta interpretación en RN-06, R15 y R19 antes de implementar.

### 3.2. Estado de la revisión

| Estado | Condición |
|---|---|
| `FINALIZADO` | El seguimiento está `FINALIZADO`; no hay próxima revisión pendiente. |
| `CON_CITA` | La revisión vigente tiene una cita en estado `PROGRAMADA`. |
| `PENDIENTE_DE_CITA` | La revisión vigente no tiene cita `PROGRAMADA` y su `fechaPrevista` es igual o anterior a hoy. |
| `SIN_CITA` | La revisión vigente no tiene cita `PROGRAMADA` y su `fechaPrevista` es posterior a hoy. |
| `NO_GENERADA` | No hay revisión vigente y el seguimiento está `ACTIVO`; se muestra `fechaProximaRevision`. |

### 3.3. Última realización

Se obtiene de `MAX(prueba.fecha_hora_realizacion)` con `prueba.estado = 'REALIZADA'`, unida a la solicitud del ciclo del seguimiento. No se usa la fecha programada de la cita: la realización efectiva es la que registra CU10. Si no hay ninguna prueba realizada, se muestra «—».

### 3.4. Orden del listado

1. Los seguimientos `ACTIVO`, por la fecha de su revisión vigente o, si no existe, por `fechaProximaRevision`, de más próxima a más lejana.
2. Los seguimientos `FINALIZADO`, por `fechaFinalizacion` de más reciente a más antigua.

## 4. Consulta de solo lectura

`ConsultaSeguimientosDAO` trabaja sobre `FabricaConexiones` y solo ejecuta `SELECT`.

### 4.1. Datos de un seguimiento

```sql
SELECT tp.nombre
FROM prescripcion_seguimiento s
JOIN tipo_prueba tp ON tp.id = s.id_tipo_prueba
WHERE s.id = ?
```

### 4.2. Ciclos, solicitudes, citas y pruebas

```sql
SELECT cs.numero_ciclo, cs.fecha_prevista, cs.id_solicitud,
       so.estado AS estado_solicitud, so.id_cita,
       c.inicio, c.estado AS estado_cita, c.id_recurso,
       p.fecha_hora_realizacion
FROM ciclo_seguimiento cs
JOIN solicitud so ON so.id = cs.id_solicitud
LEFT JOIN cita c ON c.id = so.id_cita
LEFT JOIN prueba p ON p.id_solicitud = so.id AND p.estado = 'REALIZADA'
WHERE cs.id_seguimiento = ?
ORDER BY cs.numero_ciclo ASC
```

### 4.3. Última realización

```sql
SELECT MAX(p.fecha_hora_realizacion)
FROM ciclo_seguimiento cs
JOIN solicitud so ON so.id = cs.id_solicitud
JOIN prueba p ON p.id_solicitud = so.id AND p.estado = 'REALIZADA'
WHERE cs.id_seguimiento = ?
```

El nombre del recurso se obtiene de `ICitaService.listarRecursos()`, sin leer ni modificar la tabla `recurso` desde CU05. Las consultas son compatibles con MySQL y H2 en modo MySQL (DEC-093) y no cambian ninguna tabla (RN-03).

## 5. Protocolo de sockets

`ProtocoloConsultaSeguimientos` (en `comun.protocolo`) define dos operaciones con el mismo formato y escape que `Protocolo` (DEC-057). Las atiende `OperacionesConsultaSeguimientos` en `servidor.red`.

| Operación | Petición | Respuesta |
|---|---|---|
| Listar | `CONSULTAR_SEGUIMIENTOS_PACIENTE;dni` | `OK;n;<seguimiento>*n` |
| Detalle | `OBTENER_SEGUIMIENTO_PACIENTE;dni;idSeguimiento` | `OK;<seguimiento>;n;<revision>*n` |

`<seguimiento>` tiene 21 campos:

`id;tipoPrueba;prioridad;intervaloPeriodicidad;unidadPeriodicidad;fechaPrimeraRevision;fechaProximaRevisionMostrada;fechaFin;maxRevisiones;revisionesGeneradas;estado;motivoFinalizacion;fechaFinalizacion;fechaUltimaRealizacion;estadoRevision;idCitaProximaRevision;inicioCitaProximaRevision;idRecursoCitaProximaRevision;recursoCitaProximaRevision;indicacionClinica;justificacion`

`<revision>` tiene 9 campos:

`numeroCiclo;fechaPrevista;idSolicitud;estadoSolicitud;idCita;inicioCita;estadoCita;idRecurso;recurso`

- Las fechas son `aaaa-mm-dd`; las fechas y horas, `aaaa-mm-ddThh:mm`.
- Los campos opcionales van vacíos.
- La respuesta no incluye el DNI del paciente (RN-11).
- Errores: `CAMPO_OBLIGATORIO` y `CAMPO_NO_VALIDO` con el nombre del campo, `PACIENTE_NO_ENCONTRADO`, `PACIENTE_DE_BAJA`, `SEGUIMIENTO_NO_ENCONTRADO`, `PETICION_NO_VALIDA` y `ERROR_INTERNO`. No se añaden códigos nuevos.

## 6. Trazabilidad

| Regla o criterio | Dónde | Casos de prueba |
|---|---|---|
| RN-01 · CA-03 | `ConsultaSeguimientosService.listar` y `obtener` filtran por el DNI consultado; el detalle comprueba que el seguimiento pertenece al paciente | CP-CU05-06, 18, 19 |
| RN-02 · CA-07 | `ValidadorConsultaSeguimientos` y `IPacienteService.comprobar` | CP-CU05-01 a 08, 40, 41 |
| RN-03 · CA-08 | `ConsultaSeguimientosDAO` solo ejecuta `SELECT`; el servicio no modifica entidades | CP-CU05-24, 29 |
| RN-04 | `ConsultaSeguimientosService` ordena ACTIVO y FINALIZADO | CP-CU05-10 |
| RN-05 | El servicio lee `fechaProximaRevision`, periodicidad y estado de CU07 sin recalcularlos | CP-CU05-09, 14, 15 |
| RN-06 · CA-02, CA-06 | `revisionVigente`, `estadoRevision` y `CitaProximaRevision` | CP-CU05-11 a 13, 22, 23 |
| RN-07 · CA-04 | Estado `FINALIZADO` sin próxima revisión pendiente | CP-CU05-15 |
| RN-08 | `ultimaRealizacion` a partir de `prueba.fecha_hora_realizacion` | CP-CU05-16, 17, 26 |
| RN-09 · CA-01, CA-05 | Listado, filtros y mensaje de lista vacía | CP-CU05-08, 55, 56 |
| RN-10 · CA-05 | Paciente sin seguimientos devuelve una lista vacía, no un error | CP-CU05-08 |
| RN-11 · CA-09 | `ProtocoloConsultaSeguimientos`, `ServicioConsultaSeguimientosSocket` y `OperacionesConsultaSeguimientos` | CP-CU05-31 a 48 |
| CA-10 | Cobertura de ramas ≥ 75 % en `comun`, `servidor` y `cliente` (DEC-060) | Todas las pruebas de `comun`, `servidor` y `cliente` |

## 7. Casos de prueba

Pruebas unitarias del autor (JUnit). Las del DAO usan H2 en memoria con `01_esquema.sql` (DEC-093). La pantalla se prueba a mano, en modo memoria y contra el servidor (DEC-060). Las pruebas cruzadas del caso de uso (DEC-096) las hará otra persona.

| Id. | Clase de prueba | Caso y resultado esperado |
|---|---|---|
| CP-CU05-01 | `ValidadorConsultaSeguimientosTest` | DNI nulo o vacío → CAMPO_OBLIGATORIO en dni |
| CP-CU05-02 | `ValidadorConsultaSeguimientosTest` | DNI con formato incorrecto → CAMPO_NO_VALIDO en dni |
| CP-CU05-03 | `ValidadorConsultaSeguimientosTest` | DNI válido → sin error |
| CP-CU05-04 | `ValidadorConsultaSeguimientosTest` | id de seguimiento 0 o negativo → CAMPO_NO_VALIDO en idSeguimiento |
| CP-CU05-05 | `ValidadorConsultaSeguimientosTest` | id de seguimiento positivo → sin error |
| CP-CU05-06 | `ConsultaSeguimientosServiceTest` | paciente inexistente → PACIENTE_NO_ENCONTRADO, sin consultar seguimientos |
| CP-CU05-07 | `ConsultaSeguimientosServiceTest` | paciente de baja → PACIENTE_DE_BAJA |
| CP-CU05-08 | `ConsultaSeguimientosServiceTest` | paciente sin seguimientos → lista vacía |
| CP-CU05-09 | `ConsultaSeguimientosServiceTest` | un seguimiento → tipo, periodicidad, última realización, próxima revisión y estado |
| CP-CU05-10 | `ConsultaSeguimientosServiceTest` | dos ACTIVO y dos FINALIZADO → ACTIVO primero por revisión y luego FINALIZADO por fecha de fin |
| CP-CU05-11 | `ConsultaSeguimientosServiceTest` | ciclo vigente con cita PROGRAMADA → CON_CITA con fecha, hora y recurso |
| CP-CU05-12 | `ConsultaSeguimientosServiceTest` | ciclo vigente con fecha pasada y sin cita → PENDIENTE_DE_CITA |
| CP-CU05-13 | `ConsultaSeguimientosServiceTest` | ciclo vigente con fecha futura y sin cita → SIN_CITA |
| CP-CU05-14 | `ConsultaSeguimientosServiceTest` | seguimiento ACTIVO sin ciclos → NO_GENERADA con fechaProximaRevision |
| CP-CU05-15 | `ConsultaSeguimientosServiceTest` | seguimiento FINALIZADO → FINALIZADO y sin próxima revisión pendiente |
| CP-CU05-16 | `ConsultaSeguimientosServiceTest` | dos pruebas REALIZADA → la fecha más reciente |
| CP-CU05-17 | `ConsultaSeguimientosServiceTest` | ninguna prueba REALIZADA → última realización vacía |
| CP-CU05-18 | `ConsultaSeguimientosServiceTest` | detalle de un seguimiento propio → ficha y revisiones ordenadas |
| CP-CU05-19 | `ConsultaSeguimientosServiceTest` | detalle de otro paciente o inexistente → SEGUIMIENTO_NO_ENCONTRADO |
| CP-CU05-20 | `ConsultaSeguimientosServiceTest` | cita CANCELADA en el ciclo vigente → no cuenta como CON_CITA |
| CP-CU05-21 | `ConsultaSeguimientosServiceTest` | recurso de la cita → nombre obtenido de ICitaService |
| CP-CU05-22 | `ConsultaSeguimientosServiceTest` | ciclo antiguo con cita y ciclo nuevo sin cita → prevalece el ciclo nuevo |
| CP-CU05-23 | `ConsultaSeguimientosServiceTest` | ciclo con solicitud REALIZADA y otro posterior pendiente → prevalece el pendiente |
| CP-CU05-24 | `ConsultaSeguimientosServiceTest` | consultar el listado y el detalle no cambia el estado de las entidades |
| CP-CU05-25 | `ConsultaSeguimientosDAOTest` | un ciclo con solicitud, cita y prueba → una fila con todos los datos |
| CP-CU05-26 | `ConsultaSeguimientosDAOTest` | varias pruebas REALIZADA → MAX de la fecha de realización |
| CP-CU05-27 | `ConsultaSeguimientosDAOTest` | nombre del tipo de prueba → el de `tipo_prueba` |
| CP-CU05-28 | `ConsultaSeguimientosDAOTest` | seguimiento sin ciclos → lista vacía y última realización vacía |
| CP-CU05-29 | `ConsultaSeguimientosDAOTest` | la consulta no cambia ninguna tabla (solo SELECT, RN-03) |
| CP-CU05-30 | `ConsultaSeguimientosDAOTest` | fallo de la base de datos → ErrorPersistencia |
| CP-CU05-31 | `ProtocoloConsultaSeguimientosTest` | ida y vuelta del listado con 0, 1 y 2 seguimientos |
| CP-CU05-32 | `ProtocoloConsultaSeguimientosTest` | ida y vuelta del detalle con 0, 1 y 2 revisiones |
| CP-CU05-33 | `ProtocoloConsultaSeguimientosTest` | campos opcionales vacíos → se conservan vacíos |
| CP-CU05-34 | `ProtocoloConsultaSeguimientosTest` | un texto con «;» se conserva |
| CP-CU05-35 | `ProtocoloConsultaSeguimientosTest` | número de campos incorrecto → IllegalArgumentException |
| CP-CU05-36 | `ProtocoloConsultaSeguimientosTest` | número, estado o fecha mal escritos → IllegalArgumentException |
| CP-CU05-37 | `ProtocoloConsultaSeguimientosTest` | respuesta de error con código y campo → se recupera el código |
| CP-CU05-38 | `OperacionesConsultaSeguimientosTest` | petición de listado correcta → OK y sus campos |
| CP-CU05-39 | `OperacionesConsultaSeguimientosTest` | petición de detalle correcta → OK y sus revisiones |
| CP-CU05-40 | `OperacionesConsultaSeguimientosTest` | DNI vacío → CAMPO_OBLIGATORIO con el campo dni |
| CP-CU05-41 | `OperacionesConsultaSeguimientosTest` | paciente inexistente → PACIENTE_NO_ENCONTRADO |
| CP-CU05-42 | `OperacionesConsultaSeguimientosTest` | petición con 1 o 3 argumentos → PETICION_NO_VALIDA |
| CP-CU05-43 | `OperacionesConsultaSeguimientosTest` | id de seguimiento no numérico → CAMPO_NO_VALIDO en idSeguimiento |
| CP-CU05-44 | `ServicioConsultaSeguimientosSocketTest` | listado → envía el DNI y lee las líneas |
| CP-CU05-45 | `ServicioConsultaSeguimientosSocketTest` | detalle → envía DNI e id y lee el detalle |
| CP-CU05-46 | `ServicioConsultaSeguimientosSocketTest` | error del servidor → excepción con el código y el campo |
| CP-CU05-47 | `ServicioConsultaSeguimientosSocketTest` | servidor apagado o sin respuesta → SIN_CONEXION |
| CP-CU05-48 | `ServicioConsultaSeguimientosSocketTest` | respuesta mal formada → RESPUESTA_NO_VALIDA |
| CP-CU05-49 | `ServicioConsultaSeguimientosEnMemoriaTest` | datos de ejemplo del paciente → listado y detalle |
| CP-CU05-50 | `ServicioConsultaSeguimientosEnMemoriaTest` | otro paciente o seguimiento ajeno → lista vacía o error |
| CP-CU05-51 | `FabricaServicioConsultaSeguimientosTest` | modo memoria → servicio en memoria |
| CP-CU05-52 | `FabricaServicioConsultaSeguimientosTest` | sin propiedades → socket a localhost:5050 |
| CP-CU05-53 | `FabricaServicioConsultaSeguimientosTest` | modo desconocido, puerto no numérico o fuera de rango → IllegalArgumentException |
| CP-CU05-54 | `GestorConsultaSeguimientosClienteTest` | DNI vacío o inválido → error en el campo, sin llamar al servicio |
| CP-CU05-55 | `GestorConsultaSeguimientosClienteTest` | listado correcto → filas y mensaje de resumen |
| CP-CU05-56 | `GestorConsultaSeguimientosClienteTest` | listado vacío → mensaje informativo, no error |
| CP-CU05-57 | `GestorConsultaSeguimientosClienteTest` | servicio devuelve error de negocio → resultado con mensaje |
| CP-CU05-58 | `GestorConsultaSeguimientosClienteTest` | servicio sin conexión → resultado sin conexión |
| CP-CU05-59 | `MensajesYFormatosConsultaSeguimientosTest` | mensajes de error de cada campo y de un campo desconocido |
| CP-CU05-60 | `MensajesYFormatosConsultaSeguimientosTest` | fechas dd/mm/aaaa, periodicidad, prioridad y estados |

## 8. Notas para quien revisa

- El diseño no añade tablas ni modifica `01_esquema.sql`.
- CU05 compone servicios existentes; no cambia el código de CU07, CU06, CU13, CU10 ni CU12.
- La interpretación de la revisión vigente corrige la posible ambigüedad entre `fechaProximaRevision` de CU07 y el ciclo que está realmente pendiente de cita. Antes de implementar, hay que alinear RN-06, R15 y R19 de la ficha de requisitos.
- La versión `v0.18.0` se actualizará en el PR de cierre de la iteración (DEC-098), no en este PR de documentación.
- Las pruebas cruzadas con Alberto Calvo de Mora Riballo se harán según DEC-096.
