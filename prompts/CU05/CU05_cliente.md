# CU05 · Cliente · Prompt e implementación

## Objetivo
Implementar la pantalla JavaFX y las capas de lógica y servicio de CU05 «Consultar pruebas de
seguimiento» (issue #215), reutilizando el patrón de CU03 y sin acceder directamente a la base
de datos.

## Prompt de partida (resumen)
> Implementa el cliente de CU05 siguiendo `docs/diseno/CU05/CU05_Diseno.md` y DEC-146:
> servicio socket/en memoria con fábrica, gestor de lógica, mensajes y formatos, pantalla
> `PantallaMisSeguimientos` (+ FXML), integración como pestaña del paciente y pruebas JUnit.
> El DNI/NIE se toma de `-Dradiodiagnostico.paciente` o se escribe en pantalla.

## Implementación realizada

### `cliente/servicio`
- `IServicioConsultaSeguimientos`: `listar(dni)` y `obtener(dni, idSeguimiento)`.
- `ServicioConsultaSeguimientosSocket`: una conexión por petición, `ProtocoloConsultaSeguimientos`
  y `Respuesta`; `SIN_CONEXION` si no hay servidor.
- `ServicioConsultaSeguimientosEnMemoria`: datos de ejemplo y las mismas reglas de validación.
- `FabricaServicioConsultaSeguimientos`: modo, host, puerto y DNI del paciente.
- `ExcepcionServicioConsultaSeguimientos`: código de error y detalle.

### `cliente/logica`
- `GestorConsultaSeguimientosCliente`: valida DNI e id con `ValidadorConsultaSeguimientos`, llama
  al servicio y traduce el resultado.
- `ResultadoConsultaSeguimientos`, `MensajesConsultaSeguimientos` y
  `FormatosConsultaSeguimientos`.

### `cliente/presentacion`
- `PantallaMisSeguimientos` (+ `PantallaMisSeguimientos.fxml`): listado con tipo, periodicidad,
  última realización, próxima revisión y estado; detalle con revisiones generadas y cita.
- `TareaConsultaSeguimientos`: ejecuta la petición fuera del hilo de JavaFX.
- `AplicacionCliente`: constante `PANTALLA_MIS_SEGUIMIENTOS = "mis-seguimientos"`, pestaña del
  paciente y apertura directa con `-Dradiodiagnostico.pantalla=mis-seguimientos`.

### `README.md`
- Documentadas la pestaña «Mis seguimientos (CU05)» y la pantalla `mis-seguimientos`.

## Pruebas
- `ServicioConsultaSeguimientosEnMemoriaTest`
- `FabricaServicioConsultaSeguimientosTest`
- `GestorConsultaSeguimientosClienteTest`
- `MensajesYFormatosConsultaSeguimientosTest`

## Verificación
`mvn.cmd verify` → `EXIT=0`.
Cobertura de ramas: `comun` 83,8 %, `servidor` 83,2 % y `cliente` 89,4 % (mínimo 75 %).
