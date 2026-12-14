# CU20 Integrar sistemas hospitalarios · Diseño

**RF20 · Iteración 22 · Issues #padre, #servidor y #cliente · Responsable: Álvaro Braojos Martín**
Versión 0.1 · 14/12/2026

Este documento enlaza el diseño de CU20 con la especificación (`docs/casos-de-uso/CU20/`), los diagramas (`docs/diagramas/CU20/`) y las decisiones DEC-153 a DEC-158, pendientes de aprobación.

## 1. Arquitectura en capas

| Capa | Módulo y paquete | Clases |
|---|---|---|
| Presentación | cliente · `presentacion` | `PantallaIntegraciones` (+ FXML), `TareaIntegracion` |
| Lógica del cliente | cliente · `logica` | `GestorIntegracionesCliente`, `ResultadoIntegracion`, `MensajesIntegracion`, `FormatosIntegracion` |
| Servicio de red | cliente · `servicio` | `ServicioIntegracion`, `ServicioIntegracionSocket`, `ServicioIntegracionEnMemoria`, `FabricaServicioIntegracion`, `ExcepcionServicioIntegracion` |
| Contrato compartido | comun · `dominio` y `protocolo` | `TipoSistemaExterno`, `EstadoConexion`, `SistemaExterno`, `PruebaConexion`, `ValidadorSistemaExterno`, `ProtocoloIntegracion` |
| Red del servidor | servidor · `red` | `OperacionesIntegracion` |
| Negocio | servidor · `integracion` | `IIntegracionService`, `IntegracionService`, `IntegracionException` |
| Integración (adaptadores) | servidor · `integracion` | `IAdaptadorSistemaExterno`, `RespuestaAdaptador`, `RegistroAdaptadores`, `AdaptadorSimulado` |
| Acceso a datos | servidor · `integracion` | `IntegracionDAO` |

## 2. Patrón Adaptador

`IntegracionService` no sabe con qué producto habla: pide a `RegistroAdaptadores` el adaptador del tipo del sistema y le llama con `comprobarConexion(direccion)`. Hoy `Servidor.crear` registra un `AdaptadorSimulado` por tipo (DEC-155). Integrar, por ejemplo, un PACS real es escribir `AdaptadorDicom implements IAdaptadorSistemaExterno` y registrarlo en lugar del simulado: no cambian el servicio, el protocolo ni el cliente.

El simulador no abre conexiones: responde bien a cualquier servidor salvo a los del dominio reservado `.invalid`, para poder probar a propósito una conexión fallida. Si el adaptador lanza una excepción o devuelve `null`, el servicio lo trata como prueba fallida (RN-06).

## 3. Reutilización y cambios en código existente

**Se reutiliza sin modificar:** `Protocolo`, `Respuesta`, `ErrorCampo`, `FabricaConexiones`, `ErrorPersistencia`, `ManejadorPeticiones`, `FabricaServicio` (propiedades de modo, host y puerto) y `MensajesError`.

**Se modifica:**

| Archivo | Cambio |
|---|---|
| `CodigoError` | Bloque `// --- CU20 ---` con `SISTEMA_EXTERNO_NO_ENCONTRADO`, `SISTEMA_EXTERNO_DUPLICADO` y `SISTEMA_EXTERNO_INACTIVO`. |
| `Servidor.crear` | Crear el servicio de CU20 con los adaptadores simulados y registrar sus operaciones. |
| `01_esquema.sql` y `02_datos.sql` | Tabla `sistema_externo` (DEC-157) y cuatro sistemas de ejemplo. |
| `AplicacionCliente` | Pestaña «Sistemas externos (CU20)» del administrador y pantalla `integraciones`. |

No se cambia código de ningún otro caso de uso.

## 4. Tabla y consultas

`sistema_externo (id, nombre UNIQUE, tipo, direccion, activo, estado_conexion, ultima_prueba)`, con `CHECK` en `tipo` y `estado_conexion` (DEC-157). `IntegracionDAO` usa una sentencia por operación:

- Listar: `SELECT … FROM sistema_externo ORDER BY nombre, id`.
- Nombre repetido: `SELECT COUNT(*) … WHERE LOWER(nombre) = LOWER(?) AND id <> ?`. Si aun así dos altas coinciden, el `UNIQUE` da `SQLState 23…`, que se traduce a `SISTEMA_EXTERNO_DUPLICADO`.
- Modificar: `UPDATE … SET nombre, tipo, direccion [, estado_conexion = 'SIN_PROBAR', ultima_prueba = NULL]` (lo segundo solo si cambian el tipo o la dirección, RN-04).
- Probar: `UPDATE … SET estado_conexion = ?, ultima_prueba = ?`.

## 5. Trazabilidad

| Regla o criterio | Dónde | Casos de prueba |
|---|---|---|
| RN-01 · CA-07 | `ValidadorSistemaExterno` (cliente y servidor) | CP-CU20-01 a 10, 28, 33, 73 |
| RN-02 · CA-07 | `IntegracionService`, `IntegracionDAO.existeNombre`, `UNIQUE` | CP-CU20-19, 21, 29, 32, 65, 74 |
| RN-03 · CA-04 | `IntegracionService.cambiarEstado` | CP-CU20-23, 34, 76 |
| RN-04 · CA-03 | `IntegracionService.modificarSistema`, `IntegracionDAO.actualizar` | CP-CU20-22, 30, 31, 66, 75 |
| RN-05 · CA-05, CA-06 | `IntegracionService.probarConexion` | CP-CU20-35, 37, 67, 77 |
| RN-06 · CA-05 | `IntegracionService.preguntar` | CP-CU20-36, 38 |
| RN-07 · CA-08 | `RegistroAdaptadores`, `AdaptadorSimulado` | CP-CU20-39, 41 a 43 |
| CA-01 | `IntegracionDAO.listar`, `PantallaIntegraciones` | CP-CU20-18, 26, 72 |
| CA-09 | `ServicioIntegracionSocket`, `OperacionesIntegracion`, `ServidorIntegracionTest` | CP-CU20-44 a 51, 56 a 63, 78 |
| CA-10 | `mvn verify` (JaCoCo) | Todos |

## 6. Casos de prueba

Técnicas: **clases de equivalencia** (cada tipo con sus esquemas, sistema activo/inactivo, con o sin prueba anterior, adaptador que responde, que falla, que lanza una excepción o que no existe), **valores límite** (nombre de 0, 1, 100 y 101 caracteres; dirección de 255 y 256; fecha truncada al minuto) y **conjetura de errores** (`;` en los nombres, mayúsculas en el esquema y en `.INVALID`, número de argumentos incorrecto, base de datos caída, sistema que desaparece entre la lectura y la escritura, respuesta mal formada, servidor que no responde). Las pruebas del servidor usan H2 en modo MySQL con el mismo `01_esquema.sql` (DEC-093).

| Caso | Clase de prueba | Qué se comprueba |
|---|---|---|
| CP-CU20-01 | `ValidadorSistemaExternoTest` | El identificador es obligatorio |
| CP-CU20-02 | `ValidadorSistemaExternoTest` | Nombre vacío o solo espacios → CAMPO_OBLIGATORIO |
| CP-CU20-03 | `ValidadorSistemaExternoTest` | Nombre de 1 y de 100 caracteres válido; de 101, no (sin contar espacios de los extremos) |
| CP-CU20-04 | `ValidadorSistemaExternoTest` | El tipo es obligatorio |
| CP-CU20-05 | `ValidadorSistemaExternoTest` | Dirección vacía → CAMPO_OBLIGATORIO |
| CP-CU20-06 | `ValidadorSistemaExternoTest` | Direcciones con un esquema que admite su tipo son válidas |
| CP-CU20-07 | `ValidadorSistemaExternoTest` | Esquema que no admite el tipo, sin esquema, sin servidor, con espacios o mal escrita → CAMPO_NO_VALIDO |
| CP-CU20-08 | `ValidadorSistemaExternoTest` | Dirección de 255 caracteres válida; de 256, no |
| CP-CU20-09 | `ValidadorSistemaExternoTest` | Sin tipo solo se comprueba la forma de la dirección |
| CP-CU20-10 | `ValidadorSistemaExternoTest` | ValidarDatos devuelve el primer error en el orden nombre, tipo, dirección |
| CP-CU20-11 | `ValidadorSistemaExternoTest` | Cada tipo tiene su descripción, su estándar y sus esquemas |
| CP-CU20-12 | `ValidadorSistemaExternoTest` | Copias del sistema con otro estado y con el resultado de una prueba |
| CP-CU20-13 | `ProtocoloIntegracionTest` | Las peticiones llevan la operación y los campos, con «;» escapado y vacíos para nulos |
| CP-CU20-14 | `ProtocoloIntegracionTest` | Un sistema va y vuelve igual, con y sin fecha de la última prueba |
| CP-CU20-15 | `ProtocoloIntegracionTest` | La respuesta de la prueba de conexión lleva el sistema y el mensaje |
| CP-CU20-16 | `ProtocoloIntegracionTest` | Respuestas mal formadas se rechazan con IllegalArgumentException |
| CP-CU20-17 | `ProtocoloIntegracionTest` | El tipo se lee con su nombre del protocolo y la fecha nula se escribe vacía |
| CP-CU20-18 | `IntegracionDAOTest` | Se leen todos los sistemas ordenados por nombre, con su estado y su última prueba |
| CP-CU20-19 | `IntegracionDAOTest` | El nombre se compara sin distinguir mayúsculas y sin contar el propio sistema |
| CP-CU20-20 | `IntegracionDAOTest` | Insertar guarda un sistema activo y sin probar |
| CP-CU20-21 | `IntegracionDAOTest` | Un nombre repetido que llega a la base de datos se traduce a SISTEMA_EXTERNO_DUPLICADO |
| CP-CU20-22 | `IntegracionDAOTest` | Actualizar cambia los datos y, si se pide, deja el sistema sin probar |
| CP-CU20-23 | `IntegracionDAOTest` | Activar, desactivar y guardar la prueba de conexión |
| CP-CU20-24 | `IntegracionDAOTest` | Si la base de datos no está disponible, cada operación lanza ErrorPersistencia |
| CP-CU20-25 | `IntegracionDAOTest` | Un error de SQL sin SQLState no se confunde con un nombre repetido |
| CP-CU20-26 | `IntegracionServiceTest` | Listar devuelve todos los sistemas, activos o no |
| CP-CU20-27 | `IntegracionServiceTest` | Crear guarda el sistema activo y sin probar, sin los espacios de los extremos |
| CP-CU20-28 | `IntegracionServiceTest` | Crear con datos no válidos responde el campo, antes de mirar la base de datos |
| CP-CU20-29 | `IntegracionServiceTest` | Crear con un nombre que ya existe (sin distinguir mayúsculas) → SISTEMA_EXTERNO_DUPLICADO |
| CP-CU20-30 | `IntegracionServiceTest` | Modificar solo el nombre conserva la última prueba |
| CP-CU20-31 | `IntegracionServiceTest` | Modificar la dirección o el tipo deja el sistema sin probar (RN-04) |
| CP-CU20-32 | `IntegracionServiceTest` | Modificar con sus propios datos no da duplicado; con el nombre de otro, sí |
| CP-CU20-33 | `IntegracionServiceTest` | Modificar sin id, con datos no válidos o un sistema que no existe |
| CP-CU20-34 | `IntegracionServiceTest` | Activar y desactivar; pedir el estado que ya tiene no cambia nada |
| CP-CU20-35 | `IntegracionServiceTest` | Probar un sistema que responde lo deja CORRECTA con la fecha truncada a minutos |
| CP-CU20-36 | `IntegracionServiceTest` | Probar un sistema que no responde (dominio .invalid) lo deja FALLIDA, sin error |
| CP-CU20-37 | `IntegracionServiceTest` | Probar un sistema desactivado → SISTEMA_EXTERNO_INACTIVO y no cambia su última prueba |
| CP-CU20-38 | `IntegracionServiceTest` | Sin adaptador, si el adaptador falla o si no responde nada, la prueba es FALLIDA (RN-06) |
| CP-CU20-39 | `IntegracionServiceTest` | El servicio usa el adaptador del tipo del sistema y le pasa su dirección |
| CP-CU20-40 | `IntegracionServiceTest` | Si el sistema desaparece entre la lectura y la escritura → SISTEMA_EXTERNO_NO_ENCONTRADO |
| CP-CU20-41 | `AdaptadoresTest` | El simulador responde con el estándar del tipo a cualquier servidor |
| CP-CU20-42 | `AdaptadoresTest` | El simulador no responde a los servidores del dominio reservado .invalid (también en mayúsculas) |
| CP-CU20-43 | `AdaptadoresTest` | El registro con simulados tiene un adaptador por tipo; el último registrado gana |
| CP-CU20-44 | `OperacionesIntegracionTest` | LISTAR_SISTEMAS_EXTERNOS responde con la lista |
| CP-CU20-45 | `OperacionesIntegracionTest` | CREAR_SISTEMA_EXTERNO pasa los campos; el tipo vacío llega nulo y uno desconocido es CAMPO_NO_VALIDO |
| CP-CU20-46 | `OperacionesIntegracionTest` | MODIFICAR_SISTEMA_EXTERNO pasa el id; vacío llega nulo y no numérico es CAMPO_NO_VALIDO |
| CP-CU20-47 | `OperacionesIntegracionTest` | CAMBIAR_ESTADO_SISTEMA_EXTERNO: el booleano tiene que ser true o false |
| CP-CU20-48 | `OperacionesIntegracionTest` | PROBAR_CONEXION_SISTEMA_EXTERNO responde con el sistema y el mensaje del adaptador |
| CP-CU20-49 | `OperacionesIntegracionTest` | Los errores del servicio se responden con su código y su campo |
| CP-CU20-50 | `OperacionesIntegracionTest` | Un número de argumentos incorrecto → PETICION_NO_VALIDA |
| CP-CU20-51 | `ServidorIntegracionTest` | Integración CU20: alta, modificación, activación y prueba de conexión por sockets con H2 |
| CP-CU20-52 | `FabricaServicioIntegracionTest` | Por defecto: socket a localhost y puerto por defecto |
| CP-CU20-53 | `FabricaServicioIntegracionTest` | Host y puerto indicados |
| CP-CU20-54 | `FabricaServicioIntegracionTest` | Modo memoria → datos de ejemplo |
| CP-CU20-55 | `FabricaServicioIntegracionTest` | Modo o puerto no válidos → IllegalArgumentException |
| CP-CU20-56 | `ServicioIntegracionSocketTest` | Sistemas envía LISTAR_SISTEMAS_EXTERNOS y lee la lista |
| CP-CU20-57 | `ServicioIntegracionSocketTest` | Crear envía CREAR_SISTEMA_EXTERNO y lee el sistema |
| CP-CU20-58 | `ServicioIntegracionSocketTest` | Modificar envía MODIFICAR_SISTEMA_EXTERNO con el id |
| CP-CU20-59 | `ServicioIntegracionSocketTest` | CambiarEstado envía CAMBIAR_ESTADO_SISTEMA_EXTERNO |
| CP-CU20-60 | `ServicioIntegracionSocketTest` | ProbarConexion envía PROBAR_CONEXION_SISTEMA_EXTERNO y lee el sistema y el mensaje |
| CP-CU20-61 | `ServicioIntegracionSocketTest` | Respuesta ERROR → excepción con código y detalle |
| CP-CU20-62 | `ServicioIntegracionSocketTest` | Respuesta mal formada o línea rara → RESPUESTA_NO_VALIDA |
| CP-CU20-63 | `ServicioIntegracionSocketTest` | El servidor cierra sin responder o no hay nadie escuchando → SIN_CONEXION |
| CP-CU20-64 | `ServicioIntegracionEnMemoriaTest` | Los datos de ejemplo son los de 02_datos.sql, ordenados por nombre |
| CP-CU20-65 | `ServicioIntegracionEnMemoriaTest` | Crear valida, rechaza nombres repetidos y deja el sistema activo y sin probar |
| CP-CU20-66 | `ServicioIntegracionEnMemoriaTest` | Modificar conserva la prueba si no cambian tipo ni dirección y la reinicia si cambian |
| CP-CU20-67 | `ServicioIntegracionEnMemoriaTest` | Probar: responde, no responde (.invalid), inactivo o inexistente |
| CP-CU20-68 | `ServicioIntegracionEnMemoriaTest` | Con la lista vacía el primer id es 1 |
| CP-CU20-69 | `MensajesYFormatosIntegracionTest` | Formatos de tipo, estado, acción, conexión, fecha y ejemplo de dirección |
| CP-CU20-70 | `MensajesYFormatosIntegracionTest` | Mensajes de error con la etiqueta del campo y lo que se espera |
| CP-CU20-71 | `MensajesYFormatosIntegracionTest` | El mensaje de la prueba dice si ha ido bien y añade lo que ha respondido el sistema |
| CP-CU20-72 | `GestorIntegracionesClienteTest` | Listar devuelve los sistemas y avisa si no hay ninguno |
| CP-CU20-73 | `GestorIntegracionesClienteTest` | Dar de alta un sistema válido; los datos no válidos no llegan al servicio |
| CP-CU20-74 | `GestorIntegracionesClienteTest` | Alta con un nombre repetido señala el campo «Nombre» |
| CP-CU20-75 | `GestorIntegracionesClienteTest` | Modificar sin elegir sistema señala la tabla; cambiar la dirección avisa de volver a probar |
| CP-CU20-76 | `GestorIntegracionesClienteTest` | Activar y desactivar, con su mensaje; sin elegir sistema señala la tabla |
| CP-CU20-77 | `GestorIntegracionesClienteTest` | Probar la conexión: correcta, fallida (no es un error de la operación) e inactivo |
| CP-CU20-78 | `GestorIntegracionesClienteTest` | Sin conexión se avisa sin señalar ningún campo; otros errores del servidor se traducen |

Pruebas manuales en la pantalla (modo memoria): PM-CU20-01 alta y prueba correcta; PM-CU20-02 prueba fallida del «PACS antiguo» tras activarlo; PM-CU20-03 errores de campo (dirección `dicom://` con tipo HCE, nombre repetido) marcados en rojo.
