# CU03 · Implementación de comun y servidor (uso de IA)

- **Herramienta:** Claude (asistente de IA), 07/12/2026.
- **Responsable que revisa:** Álvaro Braojos Martín.

## Prompt

> Vale, vamos a hacer mi issue que me toca ahora como hicimos con el otro.

Contexto: implementar el servidor de CU03 según DEC-099 a DEC-102, siguiendo el estilo de CU10 y CU13
(protocolo en `comun`, servicio + DAO + excepción en un paquete propio, operaciones en `red`, pruebas
con H2 según DEC-093), sin cambiar el código de CU06, CU09 ni CU10.

## Qué se generó

- `comun`: `PruebaHistorial`, `DetallePruebaHistorial`, `ValidadorHistorial`, `ProtocoloHistorial`.
- `servidor`: paquete `historial` (`IHistorialService`, `HistorialService`, `HistorialDAO`, `HistorialException`),
  `red/OperacionesHistorial` y dos líneas en `Servidor.crear`.
- Pruebas: `ValidadorHistorialTest`, `ProtocoloHistorialTest`, `HistorialServiceTest` (con H2 y datos de ejemplo
  en `BaseDatosHistorial`), `OperacionesHistorialTest` y `ServidorHistorialTest` (integración por socket).

## Qué he revisado yo

- La consulta SQL de `HistorialDAO`: solo `SELECT`, solo pruebas `REALIZADA` y solo informes `FINALIZADO`.
- Que una prueba de otro paciente da `PRUEBA_NO_ENCONTRADA`.
- Que no se crean códigos de error nuevos y que no se toca código de otros casos de uso salvo `Servidor`.
- `mvn verify` en verde en local.
