# CU19 · Cliente · Prompt e implementación

## Objetivo
Implementar la parte de cliente de CU19 «Auditar actividades»: servicios socket y en memoria, fábrica, gestor de lógica, mensajes y formatos, y la pantalla de auditoría con filtros y paginación.

## Prompt de partida (resumen)
> Implementa el cliente de CU19 como el de los demás CU: servicio de auditoría con fábrica y modo socket/en memoria, gestor de lógica con mensajes y formatos, pantalla `PantallaAuditoria` (+ FXML) con filtros y paginación, integración como pestaña del administrador y pruebas JUnit. No accedas directamente a la base de datos.

## Implementación realizada
- `cliente/servicio`: `ServicioAuditoriaSocket`, `ServicioAuditoriaEnMemoria`, su fábrica y `ExcepcionServicioAuditoria`.
- `cliente/logica`: `GestorAuditoriaCliente`, `ResultadoAuditoria`, `MensajesAuditoria` y `FormatosAuditoria`.
- `cliente/presentacion`: `PantallaAuditoria` (+ FXML) y `TareaAuditoria`.
- Pruebas: `GestorAuditoriaClientePruebasCU19Test`, `ServicioAuditoriaEnMemoriaPruebasCU19Test`, `ServicioAuditoriaSocketPruebasCU19Test`, `MensajesYFormatosAuditoriaTest` y `GestorAuditoriaClienteTest`.

## Verificación
`mvn verify` con el umbral de ramas del proyecto (≥ 75 %, DEC-033 / DEC-060).
