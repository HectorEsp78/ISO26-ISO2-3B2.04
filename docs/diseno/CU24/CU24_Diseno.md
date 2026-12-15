# CU24 Crear copia de seguridad · Diseño

**RF24 · Iteración 24 · Issues #267 (padre), #268 (servidor), #269 (cliente) · Responsable: Héctor Espinosa Navarro**
Versión 0.3 · 15/12/2026 (implementación del servidor y del cliente)

Este documento enlaza el diseño de CU24 con la especificación (`docs/casos-de-uso/CU24/`), los diagramas (`docs/diagramas/CU24/`) y las decisiones DEC-164 a DEC-168, pendientes de aprobación.

## 1. Arquitectura en capas

| Capa | Módulo y paquete | Clases |
|---|---|---|
| Presentación | cliente · `presentacion` | `PantallaCopiasSeguridad`, `TareaCopiasSeguridad` |
| Lógica del cliente | cliente · `logica` | `GestorCopiasSeguridadCliente`, `ResultadoCopiasSeguridad`, `MensajesCopiasSeguridad`, `FormatosCopiasSeguridad` |
| Servicio de red | cliente · `servicio` | `ServicioCopiasSeguridad`, `ServicioCopiasSeguridadSocket`, `ServicioCopiasSeguridadEnMemoria`, `FabricaServicioCopiasSeguridad`, `ExcepcionServicioCopiasSeguridad` |
| Contrato compartido | comun · `dominio` y `protocolo` | `CopiaSeguridad`, `MotivoFalloCopia`, `ProtocoloCopiasSeguridad` |
| Red del servidor | servidor · `red` | `OperacionesCopiasSeguridad` |
| Negocio | servidor · `copiasseguridad` | `ICopiaSeguridadService`, `CopiaSeguridadService`, `CopiaSeguridadException`, `AlmacenCopias` |
| Volcado | servidor · `copiasseguridad` | `IVolcadorBaseDatos`, `VolcadorMysqldump`, `DatosConexionMysql`, `IEjecutorProcesos`, `EjecutorProcesos`, `ResultadoProceso` |

Del análisis al diseño: `GestorCopiasSeguridad` se reparte entre `CopiaSeguridadService` (servidor) y `GestorCopiasSeguridadCliente` (cliente); `CarpetaCopias` pasa a ser `AlmacenCopias`, e `InterfazVolcadoBD`, la interfaz `IVolcadorBaseDatos` con su implementación `VolcadorMysqldump`.

## 2. Volcado y almacén

**Crear una copia** (`CopiaSeguridadService.crearCopia`, ver `CU24_Diseno_Secuencia`):

1. `enCurso.compareAndSet(false, true)` (un `AtomicBoolean`, no reentrante). Si falla, `COPIA_EN_CURSO` (RN-04).
2. `almacen.prepararCarpeta()`: `Files.createDirectories` y `Files.isWritable`. Si falla, `COPIA_FALLIDA` con `DESTINO_NO_ESCRIBIBLE`.
3. `almacen.nombreLibre(LocalDateTime.now(reloj))`: `copia_radiodiagnostico_AAAAMMDD_HHMMSS.sql`; si existe, `_2`, `_3`… (RN-03).
4. `volcador.volcar(carpeta/<nombre>.parcial)`.
5. Si el volcado lanza una excepción: `almacen.descartar(parcial)` y se relanza. Si no: `almacen.publicar(parcial, nombre, fechaHora)` con `Files.move` sin `REPLACE_EXISTING` (no con `ATOMIC_MOVE`, que en Linux sustituiría el destino); si en ese instante aparece un fichero con el nombre (`FileAlreadyExistsException`), se pide otro nombre libre y se reintenta (RN-03 y RN-05). Donde hay permisos POSIX, la copia queda con `rw-------`.
6. `finally`: `enCurso.set(false)`.

**`VolcadorMysqldump.volcar(destino)`** (DEC-165):

1. Escribe un fichero temporal de credenciales con `Files.createTempFile` y permisos `rw-------` (en Windows, sin permisos POSIX, se queda con los permisos por defecto del directorio temporal del usuario):
   ```
   [client]
   user="<usuario>"
   password="<contraseña>"
   host="<host>"
   port=<puerto>
   protocol=TCP
   ```
   Las comillas y barras invertidas del usuario y la contraseña se escapan con `\`.
2. Orden: `[herramienta, --defaults-extra-file=<credenciales>, --single-transaction, --no-tablespaces, --hex-blob, --default-character-set=utf8mb4, --result-file=<destino>, <baseDatos>]`. `--defaults-extra-file` tiene que ser la primera opción.
3. `ejecutor.ejecutar(orden, 10 min)`.
4. En `finally`, borra el fichero de credenciales.
5. Comprueba el resultado, en este orden:
   - el proceso no se pudo lanzar (`IOException`): `HERRAMIENTA_NO_DISPONIBLE`;
   - el proceso se ha agotado: `TIEMPO_AGOTADO`;
   - el código de salida no es 0: `VOLCADO_FALLIDO`;
   - el fichero está vacío o su última línea no empieza por `-- Dump completed`: `VOLCADO_FALLIDO`.
   
   La salida de error de `mysqldump` (como mucho, 4 KB) se escribe en el registro del servidor, nunca en la respuesta.

**`EjecutorProcesos`**: `ProcessBuilder` con `redirectOutput(DISCARD)` y la salida de error leída en otro hilo. `waitFor(limite)`; si vence, `destroyForcibly()` y `agotado = true`.

**`DatosConexionMysql.desdeUrl`**: acepta `jdbc:mysql://host[:puerto]/baseDatos[?parámetros]`. El puerto por defecto es 3306. Cualquier otra URL lanza `IllegalArgumentException` al arrancar el servidor, no al hacer la copia.

**`AlmacenCopias.listar`**: `Files.list` de la carpeta (vacía si no existe), filtrada con `copia_radiodiagnostico_(\d{8})_(\d{6})(?:_(\d+))?\.sql`. Se ordena por fecha y hora y luego por sufijo, de forma descendente. La fecha y la hora salen del nombre y el tamaño, de `Files.size`. Una fecha imposible en el nombre (por ejemplo, `20261340`) hace que se ignore el fichero.

## 3. Protocolo (DEC-167)

| Petición | Respuesta correcta | Errores |
|---|---|---|
| `CREAR_COPIA_SEGURIDAD` | `OK;nombre;fechaHora;tamano` | `COPIA_EN_CURSO`; `COPIA_FALLIDA;motivo`; `PETICION_NO_VALIDA` si hay argumentos |
| `LISTAR_COPIAS_SEGURIDAD` | `OK;n;nombre1;fechaHora1;tamano1;…` | `PETICION_NO_VALIDA` si hay argumentos |

`fechaHora` es `uuuu-MM-dd'T'HH:mm:ss` (`ResolverStyle.STRICT`) y `tamano`, los bytes. Las dos viajan en el sobre `SESION;token;…` (DEC-162). En el cliente, `crearCopia` usa un tiempo de lectura de 11 minutos y `copias`, el de 5 segundos de siempre.

Mensajes del cliente (`MensajesCopiasSeguridad`):

| Situación | Mensaje |
|---|---|
| Copia creada | «Copia creada: *nombre* (*tamaño*)» |
| Sin copias | «Todavía no hay copias de seguridad.» |
| `COPIA_EN_CURSO` | «Ya hay una copia de seguridad en curso. Espere a que termine.» |
| `HERRAMIENTA_NO_DISPONIBLE` | «No se ha podido crear la copia: la herramienta mysqldump no está disponible en el servidor. Revise radiodiagnostico.copias.mysqldump.» |
| `DESTINO_NO_ESCRIBIBLE` | «No se ha podido crear la copia: el servidor no puede escribir en su carpeta de copias.» |
| `VOLCADO_FALLIDO` | «No se ha podido crear la copia: el volcado de la base de datos ha fallado. Consulte el registro del servidor.» |
| `TIEMPO_AGOTADO` | «No se ha podido crear la copia: el volcado ha superado el tiempo máximo de 10 minutos.» |
| `SIN_CONEXION` | El mensaje común de falta de conexión |
| `SESION_NO_VALIDA` | El de CU23: «La sesión no es válida o ha terminado. Vuelve a iniciar sesión.» (`MensajesAcceso`) |
| Lista con *n* copias | «*n* copias de seguridad.» («1 copia de seguridad.») |

Tamaño: menos de 1024 bytes se muestra en B; si no, en KB, MB, GB o TB, con un decimal y coma (`980,4 KB`), en la mayor unidad en la que el valor redondeado es menor que 1024 (1 048 575 bytes son `1,0 MB`, no `1024,0 KB`). Fecha: `dd/MM/yyyy HH:mm:ss`.

## 4. Reutilización y cambios en código existente

**Se reutiliza sin modificar:** `Protocolo` (`respuestaErrorConDetalle`), `Respuesta`, `ManejadorPeticiones` y la verificación de la sesión, `SesionCliente.envolver`, `FabricaServicio` (modo, host y puerto), `TareaSegundoPlano` y `MensajesError`.

**Se modifica:**

| Archivo | Cambio |
|---|---|
| `CodigoError` | Bloque `// --- CU24 ---` con `COPIA_EN_CURSO` y `COPIA_FALLIDA`. |
| `Configuracion` | Claves `COPIAS` y `MYSQLDUMP` y sus valores por defecto (`copias` y `mysqldump`). |
| `servidor.properties` | `radiodiagnostico.copias=copias` y `radiodiagnostico.copias.mysqldump=mysqldump`, con un comentario. |
| `Servidor.crear` | Sobrecarga nueva que recibe el `IVolcadorBaseDatos` y la carpeta de copias, y registra `OperacionesCopiasSeguridad`. Las sobrecargas que ya existen usan `IVolcadorBaseDatos.NO_CONFIGURADO` y la carpeta `copias`. |
| `Principal` | Crea `VolcadorMysqldump` con la URL, el usuario, la contraseña y la herramienta, y llama a la sobrecarga nueva. |
| `AplicacionCliente` | Pestaña «Copias de seguridad (CU24)» en la ventana del administrador y pantalla `copiasseguridad`. |
| `cliente/pom.xml` y `README.md` | Pantalla nueva en el comentario de `radiodiagnostico.pantalla` y en la documentación; claves nuevas del servidor. |
| `.gitignore` | La carpeta `copias/`, para no subir copias con datos al repositorio. |

No hay tablas nuevas. No se cambia el código de ningún otro caso de uso.

## 5. Procedimiento de restauración y prueba del Plan de calidad

La restauración se hace a mano (DEC-164). Es también la prueba de restauración del Plan de calidad para RF24 (CA-10), que se repite en It24 y antes de cada *release*, con el acta en la wiki.

1. Con el servidor arrancado y los datos de ejemplo cargados (`00_usuario.sql`, `01_esquema.sql` y `02_datos.sql`), guardar los recuentos y las sumas de comprobación de cada tabla:
   ```bash
   for t in $(mysql -u radiodiagnostico -p -N -e "SHOW TABLES" radiodiagnostico); do echo "$t $(mysql -u radiodiagnostico -p -N -e "SELECT COUNT(*) FROM $t" radiodiagnostico)"; done > recuentos_antes.txt
   mysql -u radiodiagnostico -p -N -e "CHECKSUM TABLE $(mysql -u radiodiagnostico -p -N -e "SELECT GROUP_CONCAT(table_name) FROM information_schema.tables WHERE table_schema='radiodiagnostico'")" radiodiagnostico > sumas_antes.txt
   ```
2. Crear una copia desde la pestaña «Copias de seguridad (CU24)» y apuntar su nombre.
3. Parar el servidor y **empezar a cronometrar**.
4. Borrar la base de datos y crearla vacía (con un usuario con permisos para ello, por ejemplo `root`):
   ```bash
   mysql -u root -p -e "DROP DATABASE radiodiagnostico; CREATE DATABASE radiodiagnostico CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
   ```
5. Restaurar la copia:
   ```bash
   mysql -u radiodiagnostico -p radiodiagnostico < copias/copia_radiodiagnostico_AAAAMMDD_HHMMSS.sql
   ```
6. Arrancar el servidor y **parar el cronómetro** cuando escriba «Servidor de radiodiagnóstico escuchando…».
7. Repetir el paso 1 en `recuentos_despues.txt` y `sumas_despues.txt`, y compararlos con `diff`. No debe haber diferencias.
8. Anotar en el acta de la wiki la fecha, la versión, el nombre y el tamaño de la copia, el tiempo (debe ser de menos de 30 minutos) y el resultado de los dos `diff`.

## 6. Trazabilidad

| Regla o criterio | Dónde | Casos de prueba |
|---|---|---|
| RN-01, RN-02 · CA-03, CA-05 | `VolcadorMysqldump.orden` (`--single-transaction`, sin `--databases`) | CP-CU24-16, 17; prueba de restauración |
| RN-03 · CA-04 | `AlmacenCopias.nombreLibre`, `publicar` | CP-CU24-04 a 07, 30 |
| RN-04 · CA-06 | `CopiaSeguridadService` (`tryLock`) | CP-CU24-27 |
| RN-05 · CA-07 | `CopiaSeguridadService`, `AlmacenCopias.descartar`, `VolcadorMysqldump.comprobarCompleto` | CP-CU24-08, 20 a 23, 28, 29 |
| RN-07 · CA-01, CA-09 | `AlmacenCopias.listar` | CP-CU24-01 a 03, 31 |
| RN-08 · CA-08 | `VolcadorMysqldump.escribirCredenciales` y `orden`, `OperacionesCopiasSeguridad` | CP-CU24-17 a 19, 35 |
| RN-10 · CA-07 | `EjecutorProcesos`, `VolcadorMysqldump` | CP-CU24-14, 22 |
| FA-03, FA-04 · CA-07 | `VolcadorMysqldump`, `AlmacenCopias.prepararCarpeta` | CP-CU24-09, 21 |
| FA-08 · CA-11 | `ServicioCopiasSeguridadSocket`, `GestorCopiasSeguridadCliente` | CP-CU24-41, 45 |
| CA-02 | `CopiaSeguridadService`, `GestorCopiasSeguridadCliente` | CP-CU24-26, 43 |
| CA-12 | `ProtocoloCopiasSeguridad`, `OperacionesCopiasSeguridad`, `ServicioCopiasSeguridadSocket` | CP-CU24-36 a 40, 32 a 35 |
| CA-10 | Procedimiento del apartado 5 | Prueba de restauración (acta en la wiki) |
| CA-13 | `mvn verify` (JaCoCo) | Todos |

RN-09 (solo el administrador) se cubre con la sesión de CU23 y la pestaña del administrador (DEC-136), de forma provisional hasta que CU18 compruebe los permisos en el servidor.

## 7. Casos de prueba

Técnicas: **CE** clases de equivalencia, **VL** valores límite, **CJ** conjetura de errores. El servicio se prueba con un volcador falso que escribe un fichero (o lanza la excepción pedida) y un reloj fijo a las 23:58:00 del 14/12/2026; el almacén, con una carpeta temporal de JUnit (`@TempDir`). Ninguna prueba necesita MySQL ni `mysqldump` (DEC-093).

| Id. | Clase | Técnica | Caso | Resultado esperado |
|---|---|---|---|---|
| CP-CU24-01 | `AlmacenCopias` | CE | Carpeta que no existe | Lista vacía, sin crear la carpeta |
| CP-CU24-02 | `AlmacenCopias` | CE | Tres copias de fechas distintas, una con sufijo `_2` | Ordenadas de más reciente a más antigua; la `_2` delante de la de su mismo segundo |
| CP-CU24-03 | `AlmacenCopias` | CJ | Un `.parcial`, un `notas.txt`, `copia_radiodiagnostico_20261340_250000.sql` y una carpeta con nombre de copia | Ninguno aparece en la lista |
| CP-CU24-04 | `AlmacenCopias` | CE | `nombreLibre` sin ninguna copia | `copia_radiodiagnostico_20261214_235800.sql` |
| CP-CU24-05 | `AlmacenCopias` | VL | Ya existe ese nombre / existen el nombre y `_2` | `_2` / `_3` |
| CP-CU24-06 | `AlmacenCopias` | VL | Fecha 01/01/2027 00:00:00 y 31/12/2026 23:59:59 | `20270101_000000` y `20261231_235959` |
| CP-CU24-07 | `AlmacenCopias` | CJ | `publicar` cuando ya existe el destino | No lo sustituye: publica con el siguiente nombre libre |
| CP-CU24-08 | `AlmacenCopias` | CE | `publicar` un temporal de 2048 bytes | Desaparece el `.parcial`; `CopiaSeguridad` con el nombre, la fecha del nombre y 2048 |
| CP-CU24-09 | `AlmacenCopias` | CJ | `prepararCarpeta` cuando la ruta es un fichero | `COPIA_FALLIDA`, `DESTINO_NO_ESCRIBIBLE` |
| CP-CU24-10 | `AlmacenCopias` | CE | `descartar` un temporal que existe / que no existe | Lo borra / no falla |
| CP-CU24-11 | `DatosConexionMysql` | CE | `jdbc:mysql://localhost:3306/radiodiagnostico` | `localhost`, 3306, `radiodiagnostico` |
| CP-CU24-12 | `DatosConexionMysql` | CE | Sin puerto y con `?useSSL=false` | Puerto 3306; los parámetros no forman parte del nombre |
| CP-CU24-13 | `DatosConexionMysql` | CJ | `jdbc:h2:mem:x`, sin base de datos, puerto `abc` o `70000` | `IllegalArgumentException` |
| CP-CU24-14 | `EjecutorProcesos` | CE | Orden que no existe | `IOException` al lanzar |
| CP-CU24-15 | `EjecutorProcesos` | CE | `java -version` (el ejecutable de la JVM de las pruebas) | Código 0, no agotado |
| CP-CU24-16 | `VolcadorMysqldump` | CE | Orden enviada al ejecutor falso | Empieza por la herramienta y `--defaults-extra-file`; lleva `--single-transaction`, `--no-tablespaces`, `--result-file=<destino>` y termina con la base de datos |
| CP-CU24-17 | `VolcadorMysqldump` | CJ | Contraseña `s3cr3t;"x` | No aparece en ningún elemento de la orden |
| CP-CU24-18 | `VolcadorMysqldump` | CE | Contenido del fichero de credenciales durante la ejecución | `[client]` con el usuario, la contraseña escapada, el host y el puerto |
| CP-CU24-19 | `VolcadorMysqldump` | CE | Después de volcar, bien o mal | El fichero de credenciales ya no existe |
| CP-CU24-20 | `VolcadorMysqldump` | CE | Código 0 y última línea `-- Dump completed on …` | Sin excepción |
| CP-CU24-21 | `VolcadorMysqldump` | CE | El ejecutor lanza `IOException` | `COPIA_FALLIDA`, `HERRAMIENTA_NO_DISPONIBLE` |
| CP-CU24-22 | `VolcadorMysqldump` | CE | Resultado agotado | `COPIA_FALLIDA`, `TIEMPO_AGOTADO` |
| CP-CU24-23 | `VolcadorMysqldump` | CE | Código 2 / código 0 con fichero vacío / código 0 sin la línea final | `COPIA_FALLIDA`, `VOLCADO_FALLIDO` en los tres |
| CP-CU24-24 | `VolcadorMysqldump` | CJ | Errores del proceso que contienen la contraseña | El mensaje de la excepción no la contiene |
| CP-CU24-25 | `IVolcadorBaseDatos` | CE | `NO_CONFIGURADO.volcar` | `COPIA_FALLIDA`, `HERRAMIENTA_NO_DISPONIBLE` |
| CP-CU24-26 | `CopiaSeguridadService` | CE | Crear con el volcador falso correcto | Copia `copia_radiodiagnostico_20261214_235800.sql`; está la primera en `listarCopias` |
| CP-CU24-27 | `CopiaSeguridadService` | CJ | Segunda petición mientras el volcador falso está bloqueado en otro hilo | `COPIA_EN_CURSO`; al terminar la primera, una tercera funciona |
| CP-CU24-28 | `CopiaSeguridadService` | CE | El volcador escribe medio fichero y lanza `VOLCADO_FALLIDO` | Se relanza; no queda ningún fichero en la carpeta |
| CP-CU24-29 | `CopiaSeguridadService` | CJ | El volcador lanza una `RuntimeException` | Se libera el cerrojo y se borra el temporal |
| CP-CU24-30 | `CopiaSeguridadService` | VL | Dos copias seguidas con el mismo reloj fijo | Dos ficheros, el segundo con `_2`; el primero no cambia |
| CP-CU24-31 | `CopiaSeguridadService` | CE | Listar sin copias | Lista vacía |
| CP-CU24-32 | `OperacionesCopiasSeguridad` | CE | `CREAR_COPIA_SEGURIDAD` correcta | `OK;nombre;2026-12-14T23:58:00;tamaño` |
| CP-CU24-33 | `OperacionesCopiasSeguridad` | CE | El servicio lanza `COPIA_EN_CURSO` / `COPIA_FALLIDA` con `TIEMPO_AGOTADO` | `ERROR;COPIA_EN_CURSO` / `ERROR;COPIA_FALLIDA;TIEMPO_AGOTADO` |
| CP-CU24-34 | `OperacionesCopiasSeguridad` | CE | `LISTAR_COPIAS_SEGURIDAD` con 0 y con 2 copias; cualquiera de las dos con un argumento | `OK;0` y `OK;2;…`; `PETICION_NO_VALIDA` |
| CP-CU24-35 | `OperacionesCopiasSeguridad` | CJ | Ninguna respuesta contiene la carpeta de copias del servidor | Solo nombres de fichero |
| CP-CU24-36 | `ProtocoloCopiasSeguridad` | CE | Ida y vuelta de una copia y de listas de 0, 1 y 2 | Los mismos datos |
| CP-CU24-37 | `ProtocoloCopiasSeguridad` | CJ | `n` que no cuadra con los campos, tamaño negativo, fecha sin segundos | `IllegalArgumentException` |
| CP-CU24-38 | `ProtocoloCopiasSeguridad` | CE | Peticiones | `CREAR_COPIA_SEGURIDAD` y `LISTAR_COPIAS_SEGURIDAD`, sin argumentos |
| CP-CU24-39 | `ServicioCopiasSeguridadSocket` | CE | Contra un servidor de prueba en un puerto libre: crear y listar | Los datos del servidor; la petición va dentro del sobre de la sesión si la hay |
| CP-CU24-40 | `ServicioCopiasSeguridadSocket` | CE | Respuesta `ERROR;COPIA_FALLIDA;VOLCADO_FALLIDO` | `ExcepcionServicioCopiasSeguridad` con el código y el motivo |
| CP-CU24-41 | `ServicioCopiasSeguridadSocket` | CE | Servidor apagado / respuesta mal formada | `SIN_CONEXION` / `RESPUESTA_NO_VALIDA` |
| CP-CU24-42 | `ServicioCopiasSeguridadEnMemoria` | CE | Crear dos copias y listar | Dos copias, la más reciente primero |
| CP-CU24-43 | `GestorCopiasSeguridadCliente` | CE | Crear correcto | Resultado correcto con la copia y «Copia creada: … (… MB)» |
| CP-CU24-44 | `GestorCopiasSeguridadCliente` | CE | Un fallo por cada `MotivoFalloCopia` y `COPIA_EN_CURSO` | El mensaje de la tabla del apartado 3 |
| CP-CU24-45 | `GestorCopiasSeguridadCliente` | CE | El servicio falla con `SIN_CONEXION` | Resultado sin conexión, con su mensaje |
| CP-CU24-46 | `GestorCopiasSeguridadCliente` | CE | Lista vacía | Correcto, con «Todavía no hay copias de seguridad.» |
| CP-CU24-47 | `FormatosCopiasSeguridad` | VL | 0, 1023, 1024, 1 048 576 y 1 288 490 189 bytes | `0 B`, `1023 B`, `1,0 KB`, `1,0 MB`, `1,2 GB` |
| CP-CU24-48 | `FormatosCopiasSeguridad` | CE | 14/12/2026 23:58:00 | `14/12/2026 23:58:00` |
| CP-CU24-49 | `CopiaSeguridad` | VL | Tamaño 0; nombre en blanco, tamaño -1, nombre o fecha nulos | Válido; `IllegalArgumentException` o `NullPointerException` |
| CP-CU24-50 | `ProtocoloCopiasSeguridad` | CE | `respuestaFallo(TIEMPO_AGOTADO)` leída con `Respuesta`; motivo desconocido o nulo | `COPIA_FALLIDA` y `TIEMPO_AGOTADO`; `null` |
| CP-CU24-51 | `EjecutorProcesos` | CE | `java -XX:+OpcionQueNoExisteCU24` | Código distinto de 0 y la opción en la salida de error |
| CP-CU24-52 | `EjecutorProcesos` | VL | Programa que espera un minuto, con un límite de 300 ms | Agotado, código -1 |
| CP-CU24-53 | `Servidor` (sockets, H2, sesión) | CE | Sin sesión; con sesión de `admin1`: listar, crear, listar y petición con argumento | `SESION_NO_VALIDA`; `OK;0`, la copia, la lista con la copia y `PETICION_NO_VALIDA` |
| CP-CU24-54 | `Servidor` (sockets, H2) | CE | Sobrecarga antigua de `Servidor.crear`, sin volcador | `ERROR;COPIA_FALLIDA;HERRAMIENTA_NO_DISPONIBLE` |
| CP-CU24-55 | `DatosConexionMysql` | VL | Puertos 1 y 65535 en otro servidor | Se aceptan |
| CP-CU24-56 | `VolcadorMysqldump` | CJ | Código 0 pero sin fichero de destino | `COPIA_FALLIDA`, `VOLCADO_FALLIDO` |
| CP-CU24-57 | `CopiaSeguridadService` | CE | La carpeta es un fichero | `DESTINO_NO_ESCRIBIBLE` sin llamar al volcador |
| CP-CU24-58 | `AlmacenCopias` | CE | Publicar una copia donde hay permisos POSIX | Permisos `rw-------` |
| CP-CU24-59 | `ServicioCopiasSeguridadSocket` | CE | Respuesta `ERROR;COPIA_EN_CURSO` | `ExcepcionServicioCopiasSeguridad` con `COPIA_EN_CURSO` y sin motivo |
| CP-CU24-60 | `ServicioCopiasSeguridadSocket` | CJ | Servidor que acepta y no responde, con 300 ms de espera | `SIN_CONEXION`; los tiempos por defecto son 5 s (listar) y 11 min (crear) |
| CP-CU24-61 | `ServicioCopiasSeguridadEnMemoria` | CE | Datos de ejemplo | Dos copias, la más reciente primero |
| CP-CU24-62 | `FabricaServicioCopiasSeguridad` | CE | Modo memoria; socket con host y puerto; modo desconocido; puerto `abc` y `70000` | Servicio en memoria; por sockets con ese host y puerto; `IllegalArgumentException` |
| CP-CU24-63 | `GestorCopiasSeguridadCliente` | CE | `SESION_NO_VALIDA`; `PETICION_NO_VALIDA` | El mensaje de CU23; el mensaje común |
| CP-CU24-64 | `FormatosCopiasSeguridad` | VL | 1 003 930, 1 048 575 y 2 PB | `980,4 KB`, `1,0 MB` y `2048,0 TB` |

La pantalla se prueba a mano, en modo memoria y contra el servidor (DEC-060). La prueba con MySQL y `mysqldump` reales es la de restauración del apartado 5.

En el servidor, el caso CP-CU24-27 (copia en curso) se prueba sin hilos: el volcador falso pide otra copia mientras «vuelca», lo que solo es posible porque el cerrojo no es reentrante.
