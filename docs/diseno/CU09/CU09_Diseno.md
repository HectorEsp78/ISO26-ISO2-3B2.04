# CU09 Gestionar informes · Diseño

**RF09 · Iteración 5 · Issues #40 (padre), #41 (servidor), #42 (cliente) · Responsable: Carla Dacuña**
Versión 0.2 · 01/12/2026

Este documento resume el diseño de CU09 y lo enlaza con el análisis, las decisiones y el código. Las decisiones están en `DECISIONS.md` (DEC-068 a 073, DEC-075); aquí no se repiten, se justifica su estructura.

## 1. Arquitectura en capas

| Capa | Módulo y paquete | Clases | Responsabilidad |
|---|---|---|---|
| Presentación | cliente · `presentacion` | `PantallaBusquedaInformes`, `FormularioInforme`, `VisorImagenes` (pendientes) | Mostrar datos y recoger acciones. Sin lógica (DEC-060, DEC-073). |
| Lógica del cliente | cliente · `logica` | `GestorInformesCliente`, `ResultadoInformes`, `MensajesErrorInformes` | Validar antes de enviar, traducir errores a mensajes y decidir qué se puede hacer. |
| Servicio de red | cliente · `servicio` | `ServicioInformes` (interfaz), `ServicioInformesSocket`, `ServicioInformesEnMemoria`, `FabricaServicioInformes` | Hablar con el servidor o simularlo. |
| Contrato compartido | comun | `Informe`, `ImagenDiagnostica`, `ValidadorInforme`, `ProtocoloInformes`, `CodigoError` | DTO, validaciones y protocolo comunes a cliente y servidor (DEC-055, DEC-058). |
| Red del servidor | servidor · `red` | `ServidorSockets`, `ManejadorPeticiones`, `OperacionesInformes` | Convertir líneas del protocolo en llamadas al servicio y su resultado en una respuesta. |
| Negocio | servidor · `informes` | `IInformeService`, `InformeService`, `InformeException` | Reglas RN-01 a RN-08. |
| Acceso a datos | servidor · `informes` | `InformeDAO`, `IAlmacenImagenes` y sus implementaciones | JDBC puro a `informe` e `imagen`; ficheros de imagen fuera de la base de datos (DEC-071, DEC-072). |

Cada capa solo conoce a la siguiente (por una interfaz cuando la implementación puede cambiar). Los diagramas están en `docs/diagramas/CU09/`:
`CU09_Diseno_Clases`, `CU09_Diseno_Secuencia_crear`, `_finalizar` e `_imagen`, y los mockups `CU09_Mockup_Busqueda`, `_Formulario` y `_Visor`.

## 2. Principios SOLID

| Principio | Dónde se aplica | Qué evita |
|---|---|---|
| **S** · Responsabilidad única | `InformeService` solo tiene reglas de negocio; `InformeDAO` solo SQL; `OperacionesInformes` solo protocolo; `GestorInformesCliente` solo lógica de pantalla; los ficheros de imagen están en `IAlmacenImagenes`. | Que un cambio de SQL, de protocolo o de pantalla obligue a tocar las reglas. |
| **O** · Abierto/cerrado | Un almacén DICOM, otro aviso o otra fuente de pruebas son nuevas clases que implementan `IAlmacenImagenes`, `INotificador` o `IConsultaPruebas`; `InformeService` no cambia. Un filtro nuevo en la búsqueda se añade a `FiltroInformes` sin romper los demás. | Modificar código ya probado al ampliar. |
| **L** · Sustitución de Liskov | `ServicioInformesSocket` y `ServicioInformesEnMemoria` son intercambiables en `GestorInformesCliente`; `AlmacenImagenesEnDisco` y `AlmacenImagenesEnMemoria` responden igual (ambos `IMAGEN_NO_DISPONIBLE` si falta el fichero). | Que el cliente se comporte distinto en pruebas y en producción. |
| **I** · Segregación de interfaces | `IConsultaPruebas` (1 método), `INotificador` (1) e `IAlmacenImagenes` (2): `InformeService` solo recibe lo que usa. | Dependencias grandes de CU10 y CU02. |
| **D** · Inversión de dependencias | `InformeService` depende de interfaces que se le pasan en el constructor; `Servidor.crear` es el único sitio que elige las implementaciones. Cliente igual con `FabricaServicioInformes`. | Que CU09 espere a CU10 y CU02, y pruebas imposibles sin ellos. |

**Limitación asumida:** `IInformeService` tiene 8 operaciones. Si CU03 (historial) solo necesita leer, se podría separar una interfaz de consulta. No se hace ahora porque ningún otro caso de uso la pide aún (no programar de más).

## 3. Reutilización

| Reutilizado de | Qué |
|---|---|
| Protocolo (DEC-039 y `comun`) | Formato `OPERACION;arg…` / `OK;…` / `ERROR;código[;detalle]` y `Protocolo.respuestaErrorConDetalle`. |
| Servidor de CU12 y CU13 | Patrón `I…Service` + `…Service` + `…DAO` + `…Exception`, `ManejadorPeticiones`, `FabricaConexiones`, `ScriptSql`, registro en `Servidor.crear`. |
| Cliente de CU12 y CU13 | Patrón `Servicio…` (interfaz, socket, en memoria, fábrica) y `Resultado…`. |
| Servidor de CU10 (DEC-075) | `IConsultaPruebas` y `DatosPrueba`: CU09 consulta la prueba sin duplicar su acceso a datos ni abrir un socket. |
| Pruebas | H2 en memoria con el mismo esquema que MySQL (DEC-093). |

Repetido a propósito y pendiente de acordar con el equipo: los métodos `responder` y `convertir` de `OperacionesInformes` copian la estructura de `OperacionesCitas`. Extraerlos a una clase común toca código de otros, así que se hará solo si el equipo lo aprueba.

## 4. Trazabilidad

| Requisito / regla | Decisión | Servidor | Cliente | Prueba |
|---|---|---|---|---|
| RN-01 solo pruebas realizadas | DEC-069 | `InformeService.crearInforme`, `adjuntarImagen` | — | pendiente (wiki) |
| RN-02 solo pacientes del médico | DEC-069 | `InformeService.pruebaDelMedico`, `informeDelMedico` | — | pendiente (wiki) |
| RN-03 un informe por prueba | DEC-072 | `InformeDAO.insertar` (UNIQUE de `id_prueba`) | — | pendiente (wiki) |
| RN-04 hallazgos y conclusión obligatorios | DEC-068 | `ValidadorInforme.validarTextos` | `GestorInformesCliente.crear`, `editar` | pendiente (wiki) |
| RN-05 solo se edita un borrador | DEC-072 | `InformeDAO.actualizarTextosSiBorrador` | `puedeEditar` | pendiente (wiki) |
| RN-06 finalizar avisa al paciente | DEC-069 | `InformeService.finalizarInforme`, `INotificador` | `finalizar` | pendiente (wiki) |
| RN-07 formato y tamaño de imagen | DEC-068, DEC-071 | `ValidadorInforme.validarImagen` | `subirImagen` | pendiente (wiki) |
| RN-08 imágenes de la prueba | DEC-071 | `InformeService.listarImagenes`, `obtenerImagen` | `listarImagenes`, `obtenerImagen` | pendiente (wiki) |
| Protocolo | DEC-070 | `OperacionesInformes` | `ServicioInformesSocket` | pendiente (wiki) |

La columna *Prueba* se rellena con los identificadores de caso cuando esté el diseño de casos de prueba de CU09.

## 5. Estado

- Servidor: integrado en `develop` (PR #81), con 44 tests propios y `mvn verify` en verde.
- Lógica del cliente: integrada en `develop` (PR #68).
- Pantallas JavaFX: pendientes (`presentacion`).
- Interfaz con CU10: CU09 usa `IConsultaPruebas` y `DatosPrueba` tal como los fijó CU10 (DEC-075). `InformeService` traduce la `PruebaException` de CU10 a su propia `InformeException`.
- Los avisos al paciente son simulados (`NotificadorSimulado`) hasta que exista CU02.
