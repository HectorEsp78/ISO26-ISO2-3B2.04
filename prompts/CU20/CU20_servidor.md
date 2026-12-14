# CU20 · Implementación de comun y servidor (uso de IA)

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable que revisa:** Álvaro Braojos Martín.

## Prompt

> Lo que tú veas mejor (alcance «Gestionar integraciones»).

Contexto: implementar el servidor de CU20 según DEC-153 a DEC-157, siguiendo el estilo de CU17 (validador y protocolo
en `comun`, servicio + DAO + excepción en un paquete propio, operaciones en `red`, pruebas con H2 según DEC-093), con
un adaptador por tipo de sistema externo, hoy simulado.

## Qué se generó

- `comun`: `TipoSistemaExterno`, `EstadoConexion`, `SistemaExterno`, `PruebaConexion`, `ValidadorSistemaExterno`,
  `ProtocoloIntegracion` y tres códigos nuevos en `CodigoError` (bloque CU20).
- `servidor`: paquete `integracion` (`IIntegracionService`, `IntegracionService`, `IntegracionDAO`, `IntegracionException`,
  `IAdaptadorSistemaExterno`, `RespuestaAdaptador`, `RegistroAdaptadores`, `AdaptadorSimulado`), `red/OperacionesIntegracion`
  y su registro en `Servidor.crear`; tabla `sistema_externo` y datos de ejemplo.
- Pruebas: `ValidadorSistemaExternoTest`, `ProtocoloIntegracionTest`, `IntegracionDAOTest`, `IntegracionServiceTest`,
  `AdaptadoresTest`, `OperacionesIntegracionTest` y `ServidorIntegracionTest` (H2, con `BaseDatosIntegracion`).

## Qué he revisado yo

- Que el servicio solo conoce la interfaz del adaptador y que el simulador no abre conexiones de red.
- Las reglas: nombre único, desactivar en lugar de borrar, volver a «sin probar» al cambiar tipo o dirección, y que un
  sistema externo que falla deja la prueba como fallida sin dar error.
- Que fuera del paquete nuevo solo se tocan `CodigoError`, `Servidor` y los dos scripts SQL.
- `mvn verify` en verde en local.
