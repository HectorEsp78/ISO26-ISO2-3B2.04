# CU11 Consultar estadísticas · Diseño

**RF11 · Iteración 16 · Issues #padre, #servidor y #cliente · Responsable: Álvaro Braojos Martín**
Versión 0.1 · 12/12/2026

Este documento enlaza el diseño de CU11 con la especificación (`docs/casos-de-uso/CU11/`), los diagramas (`docs/diagramas/CU11/`) y las decisiones DEC-129 a DEC-132, pendientes de aprobación.

## 1. Arquitectura en capas

| Capa | Módulo y paquete | Clases |
|---|---|---|
| Presentación | cliente · `presentacion` | `PantallaEstadisticas` (+ FXML), `TareaEstadisticas` |
| Lógica del cliente | cliente · `logica` | `GestorEstadisticasCliente`, `ResultadoEstadisticas`, `MensajesEstadisticas`, `FormatosEstadisticas` |
| Servicio de red | cliente · `servicio` | `ServicioEstadisticas`, `ServicioEstadisticasSocket`, `ServicioEstadisticasEnMemoria`, `FabricaServicioEstadisticas`, `ExcepcionServicioEstadisticas` |
| Contrato compartido | comun · `dominio` y `protocolo` | `LineaSolicitudesMedico`, `LineaEsperasMedico`, `LineaUsoRecurso`, `ValidadorEstadisticas`, `ProtocoloEstadisticas` |
| Red del servidor | servidor · `red` | `OperacionesEstadisticas` |
| Negocio | servidor · `estadisticas` | `IEstadisticasService`, `EstadisticasService`, `CalculadoraEstadisticas`, `EstadisticasException` |
| Acceso a datos | servidor · `estadisticas` | `IEstadisticasDAO`, `EstadisticasDAO`, `DatoSolicitudMedico` |

## 2. Reutilización y cambios en código existente

**Se reutiliza sin modificar:** `ValidadorSolicitud.validarMedico` (CU06), `ValidadorInformeOperativo.validarPeriodo` y `DatosEspera` (CU16), `ICitaService.listarTiposPrueba` y `listarRecursos` y la operación `LISTAR_TIPOS_PRUEBA` (CU13), `FabricaServicioSolicitudes.idMedico` (CU06), `Protocolo`, `Respuesta`, `ErrorCampo` y `FabricaConexiones`.

**Se modifica:**

| Archivo | Cambio |
|---|---|
| `Servidor.crear` | Crear el servicio de CU11 y registrar sus operaciones. |
| `AplicacionCliente` | Pestaña «Mis estadísticas (CU11)» del rol médico y pantalla `estadisticas`. |
| `cliente/pom.xml` | Pasar `-Dradiodiagnostico.medico` a `javafx:run` y añadir la pantalla al comentario. |
| `README.md` | Pestaña y pantalla nuevas. |

No hay tablas nuevas ni códigos de error nuevos.

## 3. Consulta

`EstadisticasDAO.solicitudes(idMedico, desde, hasta, idTipoPrueba)`:

```sql
SELECT s.id_tipo_prueba, s.prioridad, s.estado, s.fecha_solicitud,
       c.inicio, c.id_recurso, c.duracion_minutos, p.fecha_hora_realizacion
FROM solicitud s
LEFT JOIN cita c ON c.id = s.id_cita AND c.estado <> 'CANCELADA'
LEFT JOIN prueba p ON p.id_solicitud = s.id AND p.estado = 'REALIZADA'
WHERE s.id_medico = ? AND s.fecha_solicitud >= ? AND s.fecha_solicitud < ?
  [AND s.id_tipo_prueba = ?]
```

El periodo se traduce a `>= desde 00:00` y `< día siguiente a hasta 00:00`, como en CU03 y CU16. `id_cita` (en `solicitud`) e `id_solicitud` (en `prueba`) son únicos, así que hay una fila por solicitud.

## 4. Trazabilidad

| Regla o criterio | Dónde | Casos de prueba |
|---|---|---|
| RN-01 · CA-06 | `EstadisticasDAO` (`WHERE s.id_medico = ?`) | CP-CU11-38 |
| RN-02 | `EstadisticasDAO` (periodo por fecha de solicitud) | CP-CU11-37 |
| RN-03 · CA-03 | `CalculadoraEstadisticas.esperas`, `EstadisticasDAO` (cita no cancelada, prueba realizada) | CP-CU11-23 a 28, 35, 39 |
| RN-04 · CA-04 | `CalculadoraEstadisticas.recursos`, `LineaUsoRecurso.porcentajeDe` | CP-CU11-13, 14, 29, 30 |
| RN-05 · CA-01, CA-02 | `CalculadoraEstadisticas.solicitudes`, `LineaSolicitudesMedico` | CP-CU11-09 a 12, 22, 66 |
| RN-06 · CA-06 | `EstadisticasDAO` (solo `SELECT`, sin DNI) | CP-CU11-41, 49 |
| CA-05 | `EstadisticasService`, `EstadisticasDAO` | CP-CU11-34, 40 |
| FA-01, FA-02 · CA-07 | `ValidadorEstadisticas`, en el cliente y en el servidor | CP-CU11-01 a 08, 32, 45, 46, 63 a 65 |
| FA-03 · CA-07 | `EstadisticasService.comprobar` | CP-CU11-31, 47, 69 |
| FA-04, FA-05 | `GestorEstadisticasCliente` | CP-CU11-36, 44, 67 |
| FA-07 · CA-08, CA-09 | `ProtocoloEstadisticas`, `ServicioEstadisticasSocket`, `GestorEstadisticasCliente` | CP-CU11-15 a 21, 50 a 54, 70 |

## 5. Casos de prueba

Pruebas unitarias del autor (JUnit). Las del DAO usan H2 en memoria con `01_esquema.sql` (DEC-093). La pantalla se prueba a mano, en modo memoria y contra el servidor (DEC-060). Las pruebas del caso de uso (DEC-052) las hace otra persona.

| Id. | Clase de prueba | Caso y resultado esperado |
|---|---|---|
| CP-CU11-01 | `ValidadorEstadisticasTest` | medico1 del 01/12/2026 al 31/12/2026 → sin error |
| CP-CU11-02 | `ValidadorEstadisticasTest` | médico vacío → CAMPO_OBLIGATORIO en idMedico |
| CP-CU11-03 | `ValidadorEstadisticasTest` | médico de 21 caracteres → CAMPO_NO_VALIDO en idMedico |
| CP-CU11-04 | `ValidadorEstadisticasTest` | falta «desde» → CAMPO_OBLIGATORIO en desde |
| CP-CU11-05 | `ValidadorEstadisticasTest` | falta «hasta» → CAMPO_OBLIGATORIO en hasta |
| CP-CU11-06 | `ValidadorEstadisticasTest` | «hasta» igual a «desde» → sin error (un solo día) |
| CP-CU11-07 | `ValidadorEstadisticasTest` | «hasta» un día antes de «desde» → CAMPO_NO_VALIDO en hasta |
| CP-CU11-08 | `ValidadorEstadisticasTest` | médico nulo y sin fechas → el primer error es el del médico |
| CP-CU11-09 | `LineasEstadisticasTest` | 1 pendiente, 2 citadas, 3 realizadas y 1 cancelada → 7 solicitudes y 75 % de adherencia |
| CP-CU11-10 | `LineasEstadisticasTest` | ninguna solicitud realizada ni cancelada → sin adherencia |
| CP-CU11-11 | `LineasEstadisticasTest` | la línea «Total» suma cada estado de todas las líneas |
| CP-CU11-12 | `LineasEstadisticasTest` | «Total» de ninguna línea → todo a 0 y sin adherencia |
| CP-CU11-13 | `LineasEstadisticasTest` | 30 minutos de 120 en total → 25 % |
| CP-CU11-14 | `LineasEstadisticasTest` | entre todas las líneas 0 minutos → sin porcentaje |
| CP-CU11-15 | `ProtocoloEstadisticasTest` | ida y vuelta de las solicitudes con 0, 1 y 2 líneas |
| CP-CU11-16 | `ProtocoloEstadisticasTest` | ida y vuelta de los tiempos de espera, con los 12 campos en orden |
| CP-CU11-17 | `ProtocoloEstadisticasTest` | ida y vuelta del uso de recursos |
| CP-CU11-18 | `ProtocoloEstadisticasTest` | petición con tipo de prueba / sin tipo de prueba (último campo vacío) |
| CP-CU11-19 | `ProtocoloEstadisticasTest` | un nombre con «;» se conserva |
| CP-CU11-20 | `ProtocoloEstadisticasTest` | el número de líneas no cuadra con los campos → IllegalArgumentException |
| CP-CU11-21 | `ProtocoloEstadisticasTest` | número negativo, prioridad que no existe o número mal escrito → IllegalArgumentException |
| CP-CU11-22 | `CalculadoraEstadisticasTest` | cuenta las solicitudes de cada tipo por estado, en el orden de los tipos y sin tipos vacíos |
| CP-CU11-23 | `CalculadoraEstadisticasTest` | solicitud del 01/12 con cita el 04/12 → 3 días hasta la cita |
| CP-CU11-24 | `CalculadoraEstadisticasTest` | dos realizadas a los 2 y 5 días → 2 realizadas, 7 días en total, máxima 5 |
| CP-CU11-25 | `CalculadoraEstadisticasTest` | pendiente de citar desde el 01/12 y hoy es 14/12 → 13 días sin cita |
| CP-CU11-26 | `CalculadoraEstadisticasTest` | cita el mismo día de la solicitud → 0 días, y cuenta en la media |
| CP-CU11-27 | `CalculadoraEstadisticasTest` | cita anterior a la solicitud (datos incoherentes) → 0 días, nunca negativo |
| CP-CU11-28 | `CalculadoraEstadisticasTest` | cada tipo y prioridad va en su línea, de más a menos prioridad |
| CP-CU11-29 | `CalculadoraEstadisticasTest` | suma citas y minutos por recurso; las solicitudes sin cita no cuentan |
| CP-CU11-30 | `CalculadoraEstadisticasTest` | dos recursos con citas → una línea cada uno, en el orden de los recursos |
| CP-CU11-31 | `EstadisticasServiceTest` | tipo de prueba inexistente → CAMPO_NO_VALIDO en idTipoPrueba, sin consultar los datos |
| CP-CU11-32 | `EstadisticasServiceTest` | «hasta» anterior a «desde» → CAMPO_NO_VALIDO en hasta, sin consultar los datos |
| CP-CU11-33 | `EstadisticasServiceTest` | médico vacío → CAMPO_OBLIGATORIO en idMedico, sin consultar los datos |
| CP-CU11-34 | `EstadisticasServiceTest` | filtro por tipo de prueba en las tres estadísticas → solo ese tipo |
| CP-CU11-35 | `EstadisticasServiceTest` | la espera de las solicitudes sin cita llega hasta hoy (reloj del servidor) |
| CP-CU11-36 | `EstadisticasServiceTest` | sin solicitudes en el periodo → las tres listas vacías |
| CP-CU11-37 | `EstadisticasDAOTest` | entran las solicitudes desde las 00:00 de «desde» hasta las 23:59 de «hasta» |
| CP-CU11-38 | `EstadisticasDAOTest` | solo se leen las solicitudes del médico que consulta (RN-01) |
| CP-CU11-39 | `EstadisticasDAOTest` | lee la cita no cancelada y la prueba realizada; ignora la cita cancelada y la prueba cancelada |
| CP-CU11-40 | `EstadisticasDAOTest` | con filtro solo se leen las solicitudes de ese tipo de prueba |
| CP-CU11-41 | `EstadisticasDAOTest` | la consulta no cambia ninguna tabla (solo SELECT, RN-06) |
| CP-CU11-42 | `EstadisticasDAOTest` | si falla la base de datos se lanza ErrorPersistencia |
| CP-CU11-43 | `OperacionesEstadisticasTest` | petición correcta de las tres estadísticas → OK y sus campos |
| CP-CU11-44 | `OperacionesEstadisticasTest` | médico sin solicitudes en el periodo → OK;0 |
| CP-CU11-45 | `OperacionesEstadisticasTest` | fecha vacía → CAMPO_OBLIGATORIO con el campo |
| CP-CU11-46 | `OperacionesEstadisticasTest` | fecha con formato dd/mm/aaaa → CAMPO_NO_VALIDO con el campo |
| CP-CU11-47 | `OperacionesEstadisticasTest` | tipo de prueba que no es un número → CAMPO_NO_VALIDO en idTipoPrueba |
| CP-CU11-48 | `OperacionesEstadisticasTest` | petición con 3 argumentos → PETICION_NO_VALIDA |
| CP-CU11-49 | `OperacionesEstadisticasTest` | la respuesta no lleva el DNI del paciente (RN-06) |
| CP-CU11-50 | `ServicioEstadisticasSocketTest` | solicitudes → envía la petición con el médico y lee las líneas |
| CP-CU11-51 | `ServicioEstadisticasSocketTest` | esperas y recursos sin filtro → último campo vacío y líneas leídas |
| CP-CU11-52 | `ServicioEstadisticasSocketTest` | tipos de prueba del filtro con LISTAR_TIPOS_PRUEBA de CU13 |
| CP-CU11-53 | `ServicioEstadisticasSocketTest` | error del servidor → excepción con el código y el campo |
| CP-CU11-54 | `ServicioEstadisticasSocketTest` | servidor apagado / sin respuesta / respuesta mal formada → SIN_CONEXION / RESPUESTA_NO_VALIDA |
| CP-CU11-55 | `ServicioEstadisticasSocketTest` | el servicio recuerda el host y el puerto |
| CP-CU11-56 | `FabricaServicioEstadisticasTest` | modo memoria → datos de ejemplo del médico indicado |
| CP-CU11-57 | `FabricaServicioEstadisticasTest` | sin propiedades → socket a localhost:5050 y médico medico1 |
| CP-CU11-58 | `FabricaServicioEstadisticasTest` | modo desconocido, puerto no numérico o fuera de rango → IllegalArgumentException |
| CP-CU11-59 | `ServicioEstadisticasEnMemoriaTest` | todo diciembre → suma los días de cada tipo de prueba |
| CP-CU11-60 | `ServicioEstadisticasEnMemoriaTest` | solo el 9/12 y filtro por tipo → solo esa muestra |
| CP-CU11-61 | `ServicioEstadisticasEnMemoriaTest` | las esperas suman número y días y se quedan con la máxima |
| CP-CU11-62 | `ServicioEstadisticasEnMemoriaTest` | otro médico → sin datos; tipo inexistente o periodo invertido → error de campo |
| CP-CU11-63 | `GestorEstadisticasClienteTest` | «Desde» 31/02/2026 → error en el campo, sin llamar al servicio |
| CP-CU11-64 | `GestorEstadisticasClienteTest` | «Hasta» mal escrita o vacía → error en el campo, sin llamar al servicio |
| CP-CU11-65 | `GestorEstadisticasClienteTest` | médico vacío → error de médico, sin llamar al servicio |
| CP-CU11-66 | `GestorEstadisticasClienteTest` | solicitudes con datos → líneas, «Total» al final y aviso de qué es la adherencia |
| CP-CU11-67 | `GestorEstadisticasClienteTest` | periodo sin solicitudes → correcto, sin «Total» y con el mensaje de que no hay datos |
| CP-CU11-68 | `GestorEstadisticasClienteTest` | esperas y recursos con datos → sus mensajes de ayuda |
| CP-CU11-69 | `GestorEstadisticasClienteTest` | tipo de prueba inexistente → error en el campo «Tipo de prueba» |
| CP-CU11-70 | `GestorEstadisticasClienteTest` | el servicio falla con SIN_CONEXION → resultado sin conexión, con su mensaje |
| CP-CU11-71 | `GestorEstadisticasClienteTest` | error que no es de campo → mensaje general y ningún campo marcado |
| CP-CU11-72 | `MensajesYFormatosEstadisticasTest` | mensajes de error de cada campo y de un campo desconocido |
| CP-CU11-73 | `MensajesYFormatosEstadisticasTest` | fechas dd/mm/aaaa; vacía o mal escrita → vacío |
| CP-CU11-74 | `MensajesYFormatosEstadisticasTest` | porcentajes, esperas, prioridades y duraciones |
