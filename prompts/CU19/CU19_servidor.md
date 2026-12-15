# CU19 · Servidor · Prompt e implementación

## Objetivo
Implementar el servidor de CU19 «Auditar actividades»: persistencia append-only del registro, servicio, operaciones de red y captura central de eventos en el manejador de peticiones.

## Prompt de partida (resumen)
> Implementa el servidor de CU19 siguiendo `docs/diseno/CU19/CU19_Diseno.md` y DEC-169 a DEC-173: tabla de auditoría y `AuditoriaDAO` append-only; `AuditoriaService` con autorización y resolución del paciente; `OperacionesAuditoria` con `ProtocoloAuditoria`; y captura central en `ManejadorPeticiones` (sin auditar las operaciones públicas). Pruebas JUnit con H2, sin Mockito.

## Implementación realizada
- `servidor/auditoria`: `AuditoriaDAO`, `AuditoriaService`, `AuditoriaException`, `AuditoriaEventos`, `AutorizacionAuditoria`, `ResolutorPacienteAuditoria`, `IAuditoriaDAO` e `IAuditoriaService`.
- `servidor/red`: `OperacionesAuditoria` y la captura central en `ManejadorPeticiones`.
- `comun`: `CatalogoAuditoria`, `TipoAuditoria`, `EventoAuditoria`, `DatosEventoAuditoria`, `DescriptorAuditoria`, `ResultadoEvento`, `FiltroAuditoria`, `PaginaEventos`, `ProtocoloAuditoria` y `ValidadorAuditoria`.
- Pruebas: `CatalogoAuditoriaPruebasCU19Test`, `PaginaEventosPruebasCU19Test`, `ValidadorAuditoriaPruebasCU19Test`, `ProtocoloAuditoriaPruebasCU19Test`, `AuditoriaDAOPruebasCU19Test`, `AuditoriaServicePruebasCU19Test`, `ServidorAuditoriaPruebasCU19Test` y `ManejadorPeticionesAuditoriaTest`.

## Verificación
`mvn verify` con el umbral de ramas del proyecto (≥ 75 %, DEC-033 / DEC-060).
