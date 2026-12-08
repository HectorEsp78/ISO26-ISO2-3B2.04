# CU02 Enviar notificación · Diseño

**RF02 · Iteración 7 · Issues #100 (padre), #101 (servidor), #102 (cliente) · Responsable: Carla Dacuña**
Versión 0.1 · 07/12/2026

Este documento resume el diseño de CU02 y lo enlaza con el análisis, las decisiones y el código. Las decisiones están en `DECISIONS.md` (DEC-103 a DEC-107, pendientes de aprobación); aquí no se repiten, se justifica su estructura. Los diagramas están en `docs/diagramas/CU02/`.

## 1. Arquitectura en capas

| Capa | Módulo y paquete | Clases | Responsabilidad |
|---|---|---|---|
| Presentación | cliente · `presentacion` | `PantallaNotificaciones`, `TareaNotificaciones` | Mostrar la lista y el detalle y recoger la selección. Sin lógica. |
| Lógica del cliente | cliente · `logica` | `GestorNotificacionesCliente`, `ResultadoNotificaciones`, `MensajesNotificaciones`, `FormatosNotificaciones` | Llamar al servicio, traducir códigos de error a mensajes y dar formato a tipo, estado y fechas. |
| Servicio de red | cliente · `servicio` | `ServicioNotificaciones` (interfaz), `ServicioNotificacionesSocket`, `ServicioNotificacionesEnMemoria`, `FabricaServicioNotificaciones`, `ExcepcionNotificaciones` | Hablar con el servidor por sockets (o con datos de ejemplo en memoria). |
| Contrato compartido | comun | `Notificacion`, `TipoNotificacion`, `EstadoNotificacion`, `ProtocoloNotificaciones`, `CodigoError` | DTO, operaciones y códigos del protocolo. |
| Red del servidor | servidor · `red` | `OperacionesNotificaciones` | Convertir líneas del protocolo en llamadas al servicio y su resultado en la respuesta. |
| Negocio | servidor · `notificaciones` | `INotificacionService`, `NotificacionService`, `NotificacionException`, `PlantillasNotificacion`, `PlanificadorAvisos` | Reglas RN-01 a RN-10, textos y revisión periódica. |
| Acceso a datos y canal | servidor · `notificaciones` | `NotificacionDAO`, `ICanalNotificacion`, `CanalNotificacionSimulado` | JDBC puro a `notificacion`; envío al Servicio de Notificaciones. |

El cliente no accede nunca a la base de datos: todo pasa por el protocolo de sockets (DEC-039, CA-10).

## 2. Principios SOLID

| Principio | Dónde se aplica | Qué evita |
|---|---|---|
| **S** · Responsabilidad única | `NotificacionService` solo tiene reglas de negocio; `NotificacionDAO` solo SQL; `PlantillasNotificacion` solo los textos; `PlanificadorAvisos` solo el reloj; `OperacionesNotificaciones` solo el protocolo. | Que un cambio de texto, de periodo o de formato obligue a tocar la lógica. |
| **O** · Abierto/cerrado | Un servicio de notificaciones real (correo, SMS de CU20) es una nueva clase que implementa `ICanalNotificacion`. Un cuarto tipo de aviso es un valor más de `TipoNotificacion` y una plantilla. | Modificar `NotificacionService` cada vez que cambia el canal. |
| **L** · Sustitución de Liskov | `ServicioNotificacionesSocket` y `ServicioNotificacionesEnMemoria` se pueden intercambiar en `GestorNotificacionesCliente`; `CanalNotificacionSimulado` sustituye a cualquier `ICanalNotificacion`. | Que el gestor sepa con cuál habla. |
| **I** · Segregación de interfaces | `INotificador` (1 método) lo ve CU09; `INotificacionService` (3) lo ven la red y el planificador; `ICanalNotificacion` (1). `ComprobacionPaciente` (1) e `ICitaService` se usan solo por lo que se necesita. | Que `InformeService` dependa de operaciones de lectura que no usa. |
| **D** · Inversión de dependencias | `NotificacionService` recibe `NotificacionDAO`, `ICitaService`, `ICatalogoPruebas`, `ComprobacionPaciente`, `ICanalNotificacion` y `Clock` en el constructor; `Servidor.crear` es el único sitio que elige las implementaciones. | Dependencias ocultas y pruebas que necesiten base de datos real o esperar una hora. |

## 3. Reutilización

### Lo que reutilizo (no se crea ni se modifica)

| Reutilizado de | Qué |
|---|---|
| CU09 | `INotificador` y `InformeService`, sin cambios. CU02 es la implementación real de esa interfaz. |
| CU13 | `ICitaService.buscarCitas` y `obtenerCita` (sin añadir ningún método). Fechas del protocolo con `ProtocoloCitas.texto(...)`. `FormatosCitas` para formatear fechas en el cliente. Patrón `Clock` para fijar la hora en las pruebas. |
| CU12 | `ComprobacionPaciente` (la comprobación de paciente activo, DEC-061 y DEC-064). |
| CU06 | `ICatalogoPruebas.obtenerTipoPrueba`: nombre y `TipoPrueba.preparacion` del catálogo, que es el texto que se envía. No se usa `ICitaService.listarTiposPrueba` porque no devuelve la preparación. |
| Protocolo y `comun` | Formato `OPERACION;arg…` / `OK;…` / `ERROR;código[;detalle]`, `Protocolo.componer`, `descomponer`, `respuestaError*` y `Respuesta.leer`. |
| Servidor | `ManejadorPeticiones`, `FabricaConexiones`, `01_esquema.sql`, `System.Logger`, el patrón `I…Service` + `…Service` + `…DAO` + `…Exception`, pruebas con H2 (DEC-093). |
| Cliente | `FabricaServicio` (propiedades `modo`, `host`, `puerto`), el patrón `Servicio…` (interfaz, socket, en memoria, fábrica) y `Resultado…`, y el arranque por rol de `AplicacionCliente`. |

### Lo que es nuevo (solo lo que CU02 necesita)

| Módulo | Clases nuevas | Por qué hacen falta |
|---|---|---|
| comun | `Notificacion`, `TipoNotificacion`, `EstadoNotificacion`, `ProtocoloNotificaciones`; un valor en `CodigoError` | Datos y operaciones que no existen en otro caso de uso. |
| servidor | `INotificacionService`, `NotificacionService`, `NotificacionException`, `NotificacionDAO`, `ICanalNotificacion`, `CanalNotificacionSimulado`, `PlantillasNotificacion`, `PlanificadorAvisos`, `OperacionesNotificaciones` | El servicio, su acceso a datos, el canal del actor secundario, los textos, el reloj y el protocolo. |
| cliente | `ServicioNotificaciones`, `ServicioNotificacionesSocket`, `ServicioNotificacionesEnMemoria`, `FabricaServicioNotificaciones`, `ExcepcionNotificaciones`, `GestorNotificacionesCliente`, `ResultadoNotificaciones`, `MensajesNotificaciones`, `FormatosNotificaciones`, `TareaNotificaciones`, `PantallaNotificaciones` (+ FXML) | La pantalla del paciente con el mismo patrón en capas. |
| SQL | tabla `notificacion` en `01_esquema.sql` | Persistencia (CA-09). |

### Cambios en código que ya existe (los únicos)

| Fichero | Cambio | Impacto |
|---|---|---|
| `comun` · `CodigoError` | Un valor nuevo: `NOTIFICACION_NO_ENCONTRADA`. | Es compatible: no cambia los existentes. |
| `servidor` · `Servidor` | `crear` sustituye `NotificadorSimulado` por `NotificacionService`, registra las operaciones; `arrancar` y `close` arrancan y paran el planificador. | La línea que DEC-069 dejó prevista. `InformeService` no cambia. |
| `servidor` · `01_esquema.sql` | Se añade la tabla `notificacion`. | Con `CREATE TABLE IF NOT EXISTS`, no toca las demás. |
| `cliente` · `AplicacionCliente` y `cliente/pom.xml` | Rol de lanzamiento `paciente` y pantalla `notificaciones`. | Los roles `administrativo` y `medico` no cambian. |

Tres clases cliente (`ResultadoNotificaciones`, `TareaNotificaciones`, `ExcepcionNotificaciones`) repiten el patrón de `ResultadoInformes`, `TareaInformes` y `ExcepcionInformes`. Se mantiene para no acoplar CU02 a CU09. Unificarlas en una clase genérica sería una refactorización de varios casos de uso, fuera de esta iteración (DEC-107).

## 4. Contratos

**`INotificacionService`** (servidor): `listarNotificaciones(dni)`, `abrirNotificacion(dni, id)`, `revisarAvisos()`.
**`INotificador`** (CU09, sin cambios): `avisarInformeDisponible(dni, idInforme)`.
**`ICanalNotificacion`** (servidor): `enviar(notificacion)`.
**`ServicioNotificaciones`** (cliente): `listar(dni)`, `abrir(dni, id)`.
**Protocolo**: `LISTAR_NOTIFICACIONES;dni` y `ABRIR_NOTIFICACION;dni;id`, con la notificación en 11 campos (DEC-106).

## 5. Trazabilidad

| Requisito / regla | Decisión | Servidor | Cliente | Prueba |
|---|---|---|---|---|
| RN-01 solo pacientes activos | DEC-104 | `NotificacionService.avisarInformeDisponible` | — | CP-CU02-04, 05 |
| RN-02 tres tipos de notificación | DEC-103 | `TipoNotificacion`, `PlantillasNotificacion` | `FormatosNotificaciones` | CP-CU02-01, 12, 14 |
| RN-03 sin duplicados | DEC-105, DEC-106 | `NotificacionDAO` (`UNIQUE tipo + origen`) | — | CP-CU02-06, 18 |
| RN-04 recordatorio a 24 h | DEC-105 | `NotificacionService.revisarAvisos` | — | CP-CU02-10 a 13 |
| RN-05 preparación a 48 h | DEC-105 | `NotificacionService.revisarAvisos`, `PlantillasNotificacion` | — | CP-CU02-14 a 17 |
| RN-06 un fallo no revierte | DEC-104, DEC-105 | `NotificacionService` (captura del envío) | — | CP-CU02-07, 08, 19 |
| RN-07 solo las suyas | DEC-106 | `NotificacionDAO.buscarDelPaciente` | `GestorNotificacionesCliente.abrir` | CP-CU02-21 a 23 |
| RN-08 sin datos clínicos | DEC-103 | `PlantillasNotificacion.informeDisponible` | — | CP-CU02-02 |
| RN-09 paciente provisional | DEC-107 | — | `FabricaServicioNotificaciones` | CP-CU02-27 |
| RN-10 canal simulado | DEC-104 | `ICanalNotificacion`, `CanalNotificacionSimulado` | — | CP-CU02-03 |
| Protocolo | DEC-106 | `OperacionesNotificaciones` | `ServicioNotificacionesSocket` | CP-CU02-24 a 26 |

## 6. Casos de prueba

Técnicas: **CE** clases de equivalencia, **VL** valores límite, **CJ** conjetura de errores. Se hacen con JUnit en el mismo paquete que la clase, con H2 (DEC-093), `Clock` fijo y un canal simulado que puede fallar. Las pantallas se prueban a mano (DEC-060).

| Id. | Clase | Técnica | Caso | Resultado esperado |
|---|---|---|---|---|
| CP-CU02-01 | `NotificacionService` | CE | Aviso de informe a un paciente activo | Se crea `INFORME_DISPONIBLE`, se envía y queda `ENVIADA` con fecha |
| CP-CU02-02 | `PlantillasNotificacion` | CE | Texto del aviso de informe | No contiene hallazgos ni conclusión; asunto ≤ 100 y mensaje ≤ 500 |
| CP-CU02-03 | `CanalNotificacionSimulado` | CE | Enviar una notificación | No lanza y deja registro |
| CP-CU02-04 | `NotificacionService` | CE | Aviso a un DNI inexistente | `NotificacionException` y no se guarda nada |
| CP-CU02-05 | `NotificacionService` | CE | Aviso a un paciente de baja | `NotificacionException` y no se guarda nada |
| CP-CU02-06 | `NotificacionService` | CE | Mismo aviso de informe dos veces | Una sola notificación; la segunda no falla |
| CP-CU02-07 | `NotificacionService` | CE | El canal falla al enviar el aviso de informe | Queda `PENDIENTE` con 1 intento y no se lanza excepción |
| CP-CU02-08 | `NotificacionService` | CJ | El canal lanza una excepción inesperada | Se captura y se registra; CU09 no se ve afectado |
| CP-CU02-09 | `NotificacionService` | CE | Revisión sin citas | No se crea ni envía nada; devuelve 0 |
| CP-CU02-10 | `NotificacionService` | VL | Cita que empieza justo dentro de 24 h | Se crea el recordatorio |
| CP-CU02-11 | `NotificacionService` | VL | Cita que empieza dentro de 24 h y 1 min | No se crea recordatorio (solo preparación, si procede) |
| CP-CU02-12 | `NotificacionService` | CE | Cita `PROGRAMADA` dentro de 24 h | Recordatorio con fecha, hora y tipo de prueba |
| CP-CU02-13 | `NotificacionService` | CE | Cita `CANCELADA` o `REALIZADA` | No se genera ningún aviso |
| CP-CU02-14 | `NotificacionService` | CE | Cita a 30 h con tipo de prueba con preparación | Se crea `PREPARACION_PRUEBA` con ese texto, y no recordatorio |
| CP-CU02-15 | `NotificacionService` | VL | Cita que empieza a 48 h y a 48 h y 1 min | Con 48 h se crea; con 48 h y 1 min, no |
| CP-CU02-16 | `NotificacionService` | CE | Tipo con preparación vacía | No se crea aviso de preparación |
| CP-CU02-17 | `NotificacionService` | CJ | Tipo con «No requiere preparación» (también en mayúsculas o con espacios) | No se crea aviso de preparación |
| CP-CU02-18 | `NotificacionService` | CE | Dos revisiones seguidas sobre la misma cita | No se duplican los avisos |
| CP-CU02-19 | `NotificacionService` | VL | Reintentos de un envío que falla (1.º, 3.º y 4.º) | El 3.º lo deja con 3 intentos; el 4.º no se intenta |
| CP-CU02-20 | `NotificacionService` | CE | Pendiente que al reintentar se envía bien | Pasa a `ENVIADA` con fecha |
| CP-CU02-21 | `NotificacionService` | CE | Listar las de un paciente | Solo las suyas, de más reciente a más antigua |
| CP-CU02-22 | `NotificacionService` | CE | Abrir una notificación propia no leída | Devuelve la notificación en `LEIDA` con fecha |
| CP-CU02-23 | `NotificacionService` | CJ | Abrir una ajena o inexistente | `NOTIFICACION_NO_ENCONTRADA` y no cambia nada |
| CP-CU02-24 | `OperacionesNotificaciones` | CE | `LISTAR_NOTIFICACIONES` con DNI vacío | `ERROR;CAMPO_OBLIGATORIO;dni` |
| CP-CU02-25 | `OperacionesNotificaciones` | CE | `ABRIR_NOTIFICACION` con id no numérico | `ERROR;CAMPO_NO_VALIDO;id` |
| CP-CU02-26 | `ProtocoloNotificaciones` | CJ | Notificación con `;` y saltos de línea en el texto | Ida y vuelta sin perder datos |
| CP-CU02-27 | `FabricaServicioNotificaciones` | CE | Sin propiedad de paciente / con propiedad | DNI por defecto / el indicado |
| CP-CU02-28 | `GestorNotificacionesCliente` | CE | Lista vacía | Resultado correcto con mensaje «no hay notificaciones» (FA-07) |
| CP-CU02-29 | `GestorNotificacionesCliente` | CE | Sin conexión con el servidor | Resultado con `sinConexion` y mensaje claro (FA-09) |
| CP-CU02-30 | `FormatosNotificaciones` | CE | Texto de cada tipo y estado | Los 3 tipos y los 3 estados tienen texto |
| CP-CU02-31 | `PlanificadorAvisos` | CE | Se arranca con periodo corto y se detiene | Llama a `revisarAvisos` y para sin hilos colgados |

## 7. Estado

- Análisis: PR #103, con la ficha ampliada y los diagramas.
- Diseño: este documento, los diagramas de `docs/diagramas/CU02/` y las DEC-103 a DEC-107, pendientes de aprobación.
- Servidor y cliente: pendientes (issues #101 y #102).
- Versión: 1.2.0 del producto y de `comun`, `servidor` y `cliente`, que se fija en el PR de cierre de la iteración (guía de versionado, DEC-098; sería 1.1.0 si CU02 se cierra antes que CU01).
- Los valores entre corchetes de la ficha (24 h, 48 h, 3 reintentos, revisión cada hora) quedan fijados en DEC-105 y deben confirmarlos el equipo.
- El canal de envío es simulado hasta que exista un servicio real (CU20).
