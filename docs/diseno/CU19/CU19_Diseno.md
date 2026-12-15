# CU19 Auditar actividades · Diseño

**RF19 · Iteración 21 · Issues #245 (padre), #247 (servidor) y #248 (cliente) · Responsable: Pablo Pardo Sánchez**
Versión 0.1 · 15/12/2026

Este documento enlaza el diseño de CU19 con la especificación (`docs/casos-de-uso/CU19/`), los diagramas (`docs/diagramas/CU19/`) y las decisiones DEC-169 a DEC-173, pendientes de aprobación.

## 1. Arquitectura en capas

| Capa | Módulo y paquete | Clases |
|---|---|---|
| Presentación | cliente · `presentacion` | `PantallaAuditoria` (+ FXML), `TareaAuditoria` |
| Lógica del cliente | cliente · `logica` | `GestorAuditoriaCliente`, `ResultadoAuditoria`, `MensajesAuditoria`, `FormatosAuditoria` |
| Servicio de red | cliente · `servicio` | `IServicioAuditoria`, `ServicioAuditoriaSocket`, `ServicioAuditoriaEnMemoria`, `FabricaServicioAuditoria`, `ExcepcionServicioAuditoria` |
| Contrato compartido | comun · `dominio` y `protocolo` | `EventoAuditoria`, `ResultadoEvento`, `TipoAuditoria`, `FiltroAuditoria`, `PaginaEventos`, `DatosEventoAuditoria`, `ValidadorAuditoria`, `ProtocoloAuditoria` |
| Red del servidor | servidor · `red` | `ManejadorPeticiones`, `OperacionesAuditoria` |
| Negocio | servidor · `auditoria` | `IAuditoriaService`, `AuditoriaService`, `AuditoriaEventos`, `AutorizacionAuditoria`, `AuditoriaException`, `CatalogoAuditoria`, `ResolutorPacienteAuditoria` |
| Acceso a datos | servidor · `auditoria` | `IAuditoriaDAO`, `AuditoriaDAO` |

## 2. Reutilización y cambios en código existente

**Se reutiliza sin modificar:**

- `IPacienteService.comprobar(dni)` (CU12), para comprobar que el paciente de un filtro existe (FA-03).
- `Protocolo`, `CodigoError`, `ErrorCampo` y `FabricaConexiones` (CU12).

**Se modifica:**

| Archivo | Cambio |
|---|---|
| `ManejadorPeticiones` | Se modifica para capturar centralmente tras atender cada operación auditada. |
| `CodigoError` | Añadir el bloque `// --- CU19 ---` con `ACCESO_DENEGADO` y `EVENTO_NO_ENCONTRADO`. |
| `01_esquema.sql` | Crear la tabla `auditoria` (apartado 5). |
| `Servidor.crear` | Crear `AuditoriaService` y registrar `OperacionesAuditoria`; conectar `ManejadorPeticiones` con `IAuditoriaService`, `CatalogoAuditoria` y `ResolutorPacienteAuditoria`. |
| Servicios de CU03–CU15 | Se eliminan las llamadas a `IAuditoriaService.registrar`; ya no se tocan para auditoría. |
| `AplicacionCliente` | Añadir `PANTALLA_AUDITORIA` y la pestaña «Auditoría (CU19)» del rol administrador. |
| `cliente/pom.xml` | Añadir la pantalla a `-Dradiodiagnostico.pantalla`. El cliente toma usuario/rol de `SesionCliente` (CU23), no de propiedades. |
| `README.md` | Documentar la pestaña y la pantalla nuevas. |

La implementación se reparte entre `feature/CU19-servidor` y `feature/CU19-cliente`. CU19 no modifica ninguna regla de negocio de los casos de uso que audita: solo los observa.

## 3. Captura automática de eventos

### 3.1. Qué se audita

| CU | Operación | acceso_clinico |
|---|---|---|
| CU12 | `ALTA_PACIENTE` | FALSE |
| CU12 | `MODIFICAR_PACIENTE` | FALSE |
| CU12 | `BAJA_PACIENTE` | FALSE |
| CU13 | `ASIGNAR_CITA` | TRUE |
| CU13 | `REPROGRAMAR_CITA` | TRUE |
| CU13 | `CANCELAR_CITA` | TRUE |
| CU01 | `CONFIRMAR_CITA` | TRUE |
| CU01 | `SOLICITAR_CAMBIO_CITA` | TRUE |
| CU01 | `CANCELAR_CITA_PACIENTE` | TRUE |
| CU02 | `ABRIR_NOTIFICACION` | FALSE |
| CU06 | `CREAR_SOLICITUD` | TRUE |
| CU06 | `OBTENER_SOLICITUD` | TRUE |
| CU06 | `BUSCAR_SOLICITUDES` | TRUE |
| CU07 | `PRESCRIBIR_SEGUIMIENTO` | TRUE |
| CU07 | `FINALIZAR_SEGUIMIENTO` | TRUE |
| CU07 | `OBTENER_SEGUIMIENTO` | TRUE |
| CU07 | `BUSCAR_SEGUIMIENTOS` | TRUE |
| CU08 | `CANCELAR_SOLICITUD` | TRUE |
| CU08 | `OBTENER_DETALLE_SOLICITUD` | TRUE |
| CU04 | `REGISTRAR_INCIDENCIA` | TRUE |
| CU04 | `REGISTRAR_ENCUESTA` | FALSE |
| CU09 | `CREAR_INFORME` | TRUE |
| CU09 | `EDITAR_INFORME` | TRUE |
| CU09 | `FINALIZAR_INFORME` | TRUE |
| CU09 | `SUBIR_IMAGEN` | TRUE |
| CU09 | `BUSCAR_INFORMES` | TRUE |
| CU09 | `OBTENER_INFORME` | TRUE |
| CU09 | `LISTAR_IMAGENES` | TRUE |
| CU09 | `OBTENER_IMAGEN` | TRUE |
| CU10 | `REGISTRAR_PRUEBA` | TRUE |
| CU10 | `CANCELAR_PRUEBA` | TRUE |
| CU10 | `ANADIR_INCIDENCIA` | TRUE |
| CU10 | `LISTAR_SOLICITUDES_PENDIENTES` | TRUE |
| CU10 | `BUSCAR_PRUEBAS` | TRUE |
| CU10 | `OBTENER_PRUEBA` | TRUE |
| CU14 | `CREAR_AGENDA` | FALSE |
| CU14 | `CERRAR_AGENDA` | FALSE |
| CU14 | `ELIMINAR_AGENDA` | FALSE |
| CU14 | `ANADIR_FRANJA` | FALSE |
| CU14 | `MODIFICAR_FRANJA` | FALSE |
| CU14 | `BLOQUEAR_FRANJA` | FALSE |
| CU14 | `DESBLOQUEAR_FRANJA` | FALSE |
| CU15 | `REGISTRAR_ESPERA` | TRUE |
| CU15 | `CAMBIAR_PRIORIDAD_ESPERA` | TRUE |
| CU15 | `ASIGNAR_HUECO_ESPERA` | TRUE |
| CU15 | `RETIRAR_ESPERA` | TRUE |
| CU15 | `LISTAR_ESPERA` | TRUE |
| CU17 | `CREAR_TIPO_PRUEBA` | FALSE |
| CU17 | `MODIFICAR_TIPO_PRUEBA` | FALSE |
| CU17 | `CAMBIAR_ESTADO_TIPO_PRUEBA` | FALSE |
| CU17 | `GUARDAR_HORARIO_DIA` | FALSE |
| CU20 | `CREAR_SISTEMA_EXTERNO` | FALSE |
| CU20 | `MODIFICAR_SISTEMA_EXTERNO` | FALSE |
| CU20 | `CAMBIAR_ESTADO_SISTEMA_EXTERNO` | FALSE |
| CU20 | `PROBAR_CONEXION_SISTEMA_EXTERNO` | FALSE |
| CU22 | `GUARDAR_OPERACION` | TRUE/FALSE según entidad |
| CU22 | `CONFIRMAR_OPERACION` | TRUE/FALSE según entidad |
| CU22 | `DESCARTAR_OPERACION` | TRUE/FALSE según entidad |
| CU18 | `REGISTRAR_USUARIO` | FALSE |
| CU18 | `MODIFICAR_USUARIO` | FALSE |
| CU18 | `CAMBIAR_ESTADO_USUARIO` | FALSE |
| CU18 | `ACTUALIZAR_PERMISOS_ROL` | FALSE |
| CU24 | `CREAR_COPIA_SEGURIDAD` | FALSE |
| CU23 | `INICIAR_SESION` (solo fallido) | FALSE |
| CU03 | `CONSULTAR_HISTORIAL` | TRUE |
| CU03 | `OBTENER_PRUEBA_HISTORIAL` | TRUE |
| CU05 | `CONSULTAR_SEGUIMIENTOS_PACIENTE` | TRUE |
| CU05 | `OBTENER_SEGUIMIENTO_PACIENTE` | TRUE |
| CU19 | intento de consulta sin rol administrador | FALSE (`DENEGADO`) |

No se auditan las consultas que no muestran datos de paciente (RN-05). El acceso a datos clínicos se marca con `acceso_clinico = TRUE` para poder consultarlo aparte (apartado 4.4). Las operaciones de CU18 guardan como identificador el del usuario o el nombre del rol (DEF-CU19-01).

### 3.2. Cómo se captura

- `ManejadorPeticiones` conoce, por cada petición atendida, la operación, el resultado de negocio y la sesión CU23. Tras atender una operación auditada, llama a `IAuditoriaService.registrar` con el `DatosEventoAuditoria` del catálogo de operaciones (operación, descripción, módulo/CU, entidad, identificador, paciente, resultado, motivo, detalle y `acceso_clinico`).
- `AuditoriaService` completa la fecha y hora con el `Clock` del servidor y delega en `AuditoriaDAO.insertar`. La captura se hace **fuera de la transacción de negocio**, para que un fallo de auditoría no revierta la operación (RN-07). Si falla, se registra el error y se informa, pero la operación continúa con su resultado original.
- El usuario y el rol se toman de la sesión CU23 (`Sesion`); en `INICIAR_SESION` fallido se usa `rol = DESCONOCIDO`. El servidor valida que el rol es `ADMINISTRADOR` para consultar la auditoría, pero registra cualquier rol en los eventos.
- El paciente se resuelve con `ResolutorPacienteAuditoria` (`IConsultaPruebas` para imágenes/incidencias y servicios de lectura para citas, solicitudes, informes y seguimientos). No se guarda ningún dato clínico ni texto libre con información del paciente: solo identificadores (RN-06).

### 3.3. Inmutabilidad y retención

`AuditoriaDAO` solo ejecuta `INSERT` y `SELECT`; no existe `UPDATE` ni `DELETE` (RN-03). La aplicación no purga el registro (RN-10) y la copia de seguridad de CU24 incluirá la tabla `auditoria`. No hay exportación ni impresión del registro.

## 4. Consulta de solo lectura

### 4.1. Filtros y ventana por defecto

| Filtro | Obligatorio | Regla |
|---|---|---|
| Desde | Sí | `aaaa-mm-dd`; incluye el día completo; por defecto, hoy menos 30 días |
| Hasta | Sí | `aaaa-mm-dd`; incluye el día completo; no anterior a Desde; por defecto, hoy |
| Usuario | No | 1 a 20 caracteres (DEC-072); vacío = todos |
| Operación / módulo | No | Una operación o un módulo/CU; vacío = todos |
| Paciente | No | DNI o identificador; vacío = todos |
| Resultado | No | `EXITO`, `FALLO` o `DENEGADO`; vacío = todos |

`FiltroAuditoria.porDefecto(hoy)` devuelve Desde = hoy − 30 días, Hasta = hoy y `tipo = ACTIVIDADES`.

### 4.2. Validación

`ValidadorAuditoria.validarFiltros` comprueba formato y obligatoriedad (FA-01), que Hasta no sea anterior a Desde (FA-02) y los formatos de usuario y resultado. Si se filtra por paciente, `AuditoriaService` llama a `IPacienteService.comprobar` y rechaza el filtro si no existe (FA-03). El error indica el campo (CA-08).

### 4.3. Orden y paginación

- Orden: `fecha_hora DESC, id DESC` (RN-11). El `id` desempata eventos del mismo instante.
- Tamaño de página: 50. El servidor calcula `LIMIT`/`OFFSET`, el total con un `COUNT(*)` y las páginas; el cliente solo recibe la página.
- Si no hay eventos, se devuelve `PaginaEventos.vacia` (total 0) y la pantalla muestra «No hay eventos en el periodo» (FA-04, CA-09).

### 4.4. Accesos a datos clínicos

El flujo 6.3 reutiliza la misma consulta con `FiltroAuditoria.tipo = ACCESOS_CLINICOS`, que añade `acceso_clinico = TRUE`. No hay un servicio distinto.

### 4.5. Autorización

`AutorizacionAuditoria.esAdministrador(rol)` comprueba el rol de la sesión CU23. Si no es administrador, `AuditoriaService` registra un intento `DENEGADO` con motivo `ACCESO_DENEGADO` y lanza `AuditoriaException`. Es el único caso en el que una consulta de CU19 escribe: el intento denegado (FA-05). La consulta en sí no modifica datos (CA-12).

### 4.6. Detalle

`obtener(idEvento)` devuelve todos los campos del evento. Si no existe, responde `EVENTO_NO_ENCONTRADO`. El detalle es de solo lectura (CA-07).

## 5. Acceso a datos

### 5.1. Tabla `auditoria`

```sql
CREATE TABLE IF NOT EXISTS auditoria (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    fecha_hora            DATETIME     NOT NULL,
    id_usuario            VARCHAR(20)  NOT NULL,
    rol                   VARCHAR(30)  NOT NULL,
    operacion             VARCHAR(40)  NOT NULL,
    descripcion_operacion VARCHAR(120) NOT NULL DEFAULT '',
    modulo                VARCHAR(10)  NOT NULL,
    entidad               VARCHAR(30)  NOT NULL DEFAULT '',
    id_entidad            VARCHAR(40)  NOT NULL DEFAULT '',
    paciente              VARCHAR(20)  NOT NULL DEFAULT '',
    resultado             VARCHAR(10)  NOT NULL,
    motivo                VARCHAR(255) NOT NULL DEFAULT '',
    detalle               VARCHAR(255) NOT NULL DEFAULT '',
    acceso_clinico        BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_auditoria PRIMARY KEY (id),
    CONSTRAINT ck_auditoria_resultado CHECK (resultado IN ('EXITO', 'FALLO', 'DENEGADO')),
    INDEX idx_auditoria_fecha (fecha_hora),
    INDEX idx_auditoria_usuario (id_usuario, fecha_hora),
    INDEX idx_auditoria_modulo (modulo, fecha_hora),
    INDEX idx_auditoria_paciente (paciente, fecha_hora),
    INDEX idx_auditoria_acceso (acceso_clinico, fecha_hora)
);
```

No hay claves ajenas: la auditoría debe sobrevivir a las bajas lógicas y al paciente y al usuario se les guarda como identificador (no existe tabla `usuario` hasta CU23). Los índices cubren los filtros y el orden por fecha. Es compatible con MySQL y H2 en modo MySQL (DEC-093).

### 5.2. Inserción

```sql
INSERT INTO auditoria (fecha_hora, id_usuario, rol, operacion, descripcion_operacion,
                       modulo, entidad, id_entidad, paciente, resultado, motivo, detalle,
                       acceso_clinico)
VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
```

### 5.3. Consulta

```sql
SELECT id, fecha_hora, id_usuario, rol, operacion, descripcion_operacion, modulo,
       entidad, id_entidad, paciente, resultado, motivo, detalle, acceso_clinico
FROM auditoria
WHERE fecha_hora >= ? AND fecha_hora < ?
  AND (? = '' OR id_usuario = ?)
  AND (? = '' OR operacion = ?)
  AND (? = '' OR modulo = ?)
  AND (? = '' OR paciente = ?)
  AND (? = '' OR resultado = ?)
  AND (? = FALSE OR acceso_clinico = TRUE)
ORDER BY fecha_hora DESC, id DESC
LIMIT ? OFFSET ?
```

`contar` usa el mismo `WHERE` con `COUNT(*)`. `buscarPorId` hace un `SELECT` por `id`. Los filtros vacíos se representan con la cadena vacía, nunca con `NULL`.

## 6. Protocolo de sockets

`ProtocoloAuditoria` (en `comun.protocolo`) usa el formato y escape de DEC-057. Lo atiende `OperacionesAuditoria` en `servidor.red`.

| Operación | Petición | Respuesta |
|---|---|---|
| Actividades | `CONSULTAR_ACTIVIDADES;desde;hasta;usuario;operacion;paciente;resultado;pagina;tamano` | `OK;total;pagina;tamano;<evento>*n` |
| Accesos clínicos | `CONSULTAR_ACCESOS_CLINICOS;desde;hasta;usuario;operacion;paciente;resultado;pagina;tamano` | `OK;total;pagina;tamano;<evento>*n` |
| Detalle | `OBTENER_EVENTO;idEvento` | `OK;<evento>` |

`<evento>` tiene 14 campos:

`id;fechaHora;usuario;rol;operacion;descripcionOperacion;modulo;entidad;idEntidad;paciente;resultado;motivo;detalle;accesoClinico`

- Las fechas `Desde` y `Hasta` son `aaaa-mm-dd`; `fechaHora` es `aaaa-mm-ddThh:mm:ss`.
- Los campos opcionales van vacíos.
- Errores: `CAMPO_OBLIGATORIO` y `CAMPO_NO_VALIDO` con el nombre del campo, `PACIENTE_NO_ENCONTRADO`, `ACCESO_DENEGADO`, `EVENTO_NO_ENCONTRADO`, `PETICION_NO_VALIDA` y `ERROR_INTERNO`. `SIN_CONEXION` y `RESPUESTA_NO_VALIDA` los genera solo el cliente. `ACCESO_DENEGADO` y `EVENTO_NO_ENCONTRADO` son los dos códigos nuevos del bloque CU19.

## 7. Trazabilidad

| Regla o criterio | Dónde | Casos de prueba |
|---|---|---|
| RN-01 · CA-05, CA-06 | `AutorizacionAuditoria` y `AuditoriaService.consultar` | CP-CU19-11, 12, 16 |
| RN-02 | `ManejadorPeticiones` llama a `IAuditoriaService.registrar` tras cada operación auditada | CP-CU19-09 |
| RN-03 · CA-04, CA-12 | `AuditoriaDAO` solo ejecuta `INSERT` y `SELECT` | CP-CU19-21, 29 |
| RN-04 · CA-01, CA-02 | `EventoAuditoria` y `DatosEventoAuditoria` | CP-CU19-09, 10, 19 |
| RN-05 · CA-03 | `resultado`, `motivo` y `acceso_clinico` | CP-CU19-13, 16 |
| RN-06 · CA-10 | No se guardan datos clínicos ni texto libre | CP-CU19-19 |
| RN-07 · CA-11 | Captura fuera de la transacción; fallo informado sin revertir | CP-CU19-10 |
| RN-08 · CA-08 | `ValidadorAuditoria` y ventana por defecto | CP-CU19-01 a 08 |
| RN-09 | Usuario y rol de la sesión CU23 (DEC-072 histórico) | CP-CU19-12 |
| RN-10 | Retención indefinida; sin purga | CP-CU19-29 |
| RN-11 · CA-09 | Orden y `LIMIT`/`OFFSET`; página vacía | CP-CU19-17, 27 |
| CA-07 | `obtener(idEvento)` | CP-CU19-19, 20 |
| CA-13 | `ServicioAuditoriaSocket` y `OperacionesAuditoria` | CP-CU19-43 a 47 |
| CA-14 | `SIN_CONEXION` conserva los filtros | CP-CU19-54 |
| CA-15 | Cobertura de ramas ≥ 75 % en `comun`, `servidor` y `cliente` (DEC-060) | Todas las pruebas |

## 8. Casos de prueba

Pruebas unitarias del autor (JUnit). Las del DAO usan H2 en memoria con `01_esquema.sql` (DEC-093). La pantalla se prueba a mano, en modo memoria y contra el servidor (DEC-060). Las pruebas cruzadas del caso de uso (DEC-096) las hará Héctor (HectorEsp78).

| Id. | Clase de prueba | Caso y resultado esperado |
|---|---|---|
| CP-CU19-01 | `ValidadorAuditoriaTest` | Desde vacía o nula → CAMPO_OBLIGATORIO en desde |
| CP-CU19-02 | `ValidadorAuditoriaTest` | Hasta vacía o nula → CAMPO_OBLIGATORIO en hasta |
| CP-CU19-03 | `ValidadorAuditoriaTest` | Fecha con formato incorrecto → CAMPO_NO_VALIDO en el campo |
| CP-CU19-04 | `ValidadorAuditoriaTest` | Hasta anterior a Desde → CAMPO_NO_VALIDO en hasta (FA-02) |
| CP-CU19-05 | `ValidadorAuditoriaTest` | Usuario de más de 20 caracteres → CAMPO_NO_VALIDO en usuario |
| CP-CU19-06 | `ValidadorAuditoriaTest` | Resultado no reconocido → CAMPO_NO_VALIDO en resultado |
| CP-CU19-07 | `ValidadorAuditoriaTest` | Filtros válidos con opcionales vacíos → sin error |
| CP-CU19-08 | `ValidadorAuditoriaTest` | `porDefecto(hoy)` → desde hoy − 30 días, hasta hoy, tipo ACTIVIDADES |
| CP-CU19-09 | `AuditoriaServiceTest` | `registrar` → inserta con la fecha del reloj y los campos del DTO |
| CP-CU19-10 | `AuditoriaServiceTest` | El DAO falla al registrar → AuditoriaException, sin revertir la operación |
| CP-CU19-11 | `AuditoriaServiceTest` | Administrador consulta → página ordenada del más reciente al más antiguo |
| CP-CU19-12 | `AuditoriaServiceTest` | Rol no administrador → ACCESO_DENEGADO y evento DENEGADO insertado (FA-05) |
| CP-CU19-13 | `AuditoriaServiceTest` | Periodo sin eventos → PaginaEventos vacía con total 0 (FA-04) |
| CP-CU19-14 | `AuditoriaServiceTest` | Filtro por usuario → solo los eventos de ese usuario |
| CP-CU19-15 | `AuditoriaServiceTest` | Filtros por operación, módulo, paciente y resultado → cada uno acota |
| CP-CU19-16 | `AuditoriaServiceTest` | Tipo ACCESOS_CLINICOS → solo eventos con acceso_clinico = TRUE |
| CP-CU19-17 | `AuditoriaServiceTest` | Página 2 con 50 por página → offset 50 y totalPaginas correcto |
| CP-CU19-18 | `AuditoriaServiceTest` | Paciente del filtro inexistente → PACIENTE_NO_ENCONTRADO (FA-03) |
| CP-CU19-19 | `AuditoriaServiceTest` | Detalle de un evento → todos sus campos y sin datos clínicos |
| CP-CU19-20 | `AuditoriaServiceTest` | Detalle de un evento inexistente → EVENTO_NO_ENCONTRADO |
| CP-CU19-21 | `AuditoriaServiceTest` | Consultar no inserta, modifica ni borra eventos (CA-12) |
| CP-CU19-22 | `AuditoriaServiceTest` | Registrar una auditoría no cambia el resultado de la operación auditada |
| CP-CU19-23 | `AuditoriaDAOTest` | `insertar` → id generado y fila con todos los campos |
| CP-CU19-24 | `AuditoriaDAOTest` | `buscar` con filtros combinados → solo las filas que cumplen |
| CP-CU19-25 | `AuditoriaDAOTest` | `contar` con los mismos filtros → número de filas |
| CP-CU19-26 | `AuditoriaDAOTest` | `buscarPorId` existente e inexistente → evento u Optional vacío |
| CP-CU19-27 | `AuditoriaDAOTest` | Dos eventos en el mismo instante → desempata por id descendente |
| CP-CU19-28 | `AuditoriaDAOTest` | `LIMIT`/`OFFSET` → devuelve solo la página pedida |
| CP-CU19-29 | `AuditoriaDAOTest` | El DAO no ofrece UPDATE ni DELETE (RN-03, RN-10) |
| CP-CU19-30 | `AuditoriaDAOTest` | Fallo de la base de datos → ErrorPersistencia |
| CP-CU19-31 | `ProtocoloAuditoriaTest` | Ida y vuelta de CONSULTAR_ACTIVIDADES con 0, 1 y 2 eventos |
| CP-CU19-32 | `ProtocoloAuditoriaTest` | Ida y vuelta de CONSULTAR_ACCESOS_CLINICOS |
| CP-CU19-33 | `ProtocoloAuditoriaTest` | Ida y vuelta de OBTENER_EVENTO |
| CP-CU19-34 | `ProtocoloAuditoriaTest` | Campos opcionales vacíos → se conservan vacíos |
| CP-CU19-35 | `ProtocoloAuditoriaTest` | Un texto con «;» se conserva por el escape |
| CP-CU19-36 | `ProtocoloAuditoriaTest` | Número de campos incorrecto → IllegalArgumentException |
| CP-CU19-37 | `ProtocoloAuditoriaTest` | Resultado o fecha mal escritos → IllegalArgumentException |
| CP-CU19-38 | `ProtocoloAuditoriaTest` | Respuesta de error con código y campo → se recupera el código |
| CP-CU19-39 | `OperacionesAuditoriaTest` | Petición de consulta correcta → OK con total y campos |
| CP-CU19-40 | `OperacionesAuditoriaTest` | Petición de detalle correcta → OK con el evento |
| CP-CU19-41 | `OperacionesAuditoriaTest` | Rol no administrador → ACCESO_DENEGADO |
| CP-CU19-42 | `OperacionesAuditoriaTest` | id de evento no numérico → CAMPO_NO_VALIDO en idEvento |
| CP-CU19-43 | `OperacionesAuditoriaTest` | Número de argumentos incorrecto → PETICION_NO_VALIDA |
| CP-CU19-44 | `ServicioAuditoriaSocketTest` | Consultar → envía la petición y lee la página |
| CP-CU19-45 | `ServicioAuditoriaSocketTest` | Obtener → envía el id y lee el evento |
| CP-CU19-46 | `ServicioAuditoriaSocketTest` | Error del servidor → excepción con el código y el campo |
| CP-CU19-47 | `ServicioAuditoriaSocketTest` | Servidor apagado o sin respuesta → SIN_CONEXION |
| CP-CU19-48 | `ServicioAuditoriaSocketTest` | Respuesta mal formada → RESPUESTA_NO_VALIDA |
| CP-CU19-49 | `ServicioAuditoriaEnMemoriaTest` | Datos de ejemplo → consultar y obtener |
| CP-CU19-50 | `ServicioAuditoriaEnMemoriaTest` | Filtros y paginación sobre los datos de ejemplo |
| CP-CU19-51 | `FabricaServicioAuditoriaTest` | Modo memoria → servicio en memoria |
| CP-CU19-52 | `FabricaServicioAuditoriaTest` | Sin propiedades → socket a localhost:5050 |
| CP-CU19-53 | `FabricaServicioAuditoriaTest` | Modo desconocido, puerto no numérico o fuera de rango → IllegalArgumentException |
| CP-CU19-54 | `GestorAuditoriaClienteTest` | Filtros vacíos o mal formados → error en el campo, sin llamar al servicio |
| CP-CU19-55 | `GestorAuditoriaClienteTest` | Consulta correcta → filas y datos de paginación |
| CP-CU19-56 | `GestorAuditoriaClienteTest` | Consulta vacía → mensaje informativo, no error |
| CP-CU19-57 | `GestorAuditoriaClienteTest` | Servicio sin conexión → resultado sin conexión y filtros conservados |
| CP-CU19-58 | `GestorAuditoriaClienteTest` | Detalle existente e inexistente → evento o mensaje |
| CP-CU19-59 | `MensajesYFormatosAuditoriaTest` | Mensajes de error de cada campo y de un campo desconocido |
| CP-CU19-60 | `MensajesYFormatosAuditoriaTest` | Fechas dd/mm/aaaa hh:mm:ss, resultados y módulos |

## 9. Notas para quien revisa

- CU19 añade una tabla (`auditoria`) y dos códigos de error (`ACCESO_DENEGADO` y `EVENTO_NO_ENCONTRADO`); no cambia las tablas existentes.
- La captura se centraliza en `ManejadorPeticiones`, que llama a `IAuditoriaService.registrar` fuera de la transacción de negocio: un fallo de auditoría no revierte la operación (RN-07). Los servicios de CU03–CU15 ya no se tocan para auditoría.
- El registro es append-only: el DAO no implementa `UPDATE` ni `DELETE` (RN-03) y no se purga desde la aplicación (RN-10).
- No se guardan datos clínicos ni texto libre del paciente: solo identificadores (RN-06, CA-10).
- El usuario y el rol se toman de la sesión CU23; DEC-072 queda como histórico. El servidor autoriza la consulta por el rol recibido.
- No hay exportación ni impresión del registro, porque la especificación no las pide.
- La versión `v1.0.0` se actualiza en el PR de cierre de la iteración (DEC-098), no en este PR de documentación.
