# CU11 · Implementación de comun y servidor (uso de IA)

- **Herramienta:** Claude (asistente de IA), 12/12/2026.
- **Responsable que revisa:** Álvaro Braojos Martín.

## Prompt

> Vamos a hacerlo como los demás.

Contexto: implementar el servidor de CU11 según DEC-129 a DEC-131, siguiendo el estilo de CU16 y CU03
(protocolo en `comun`, servicio + DAO + calculadora + excepción en un paquete propio, operaciones en `red`,
pruebas con H2 según DEC-093), sin cambiar el código de CU06, CU10, CU13 ni CU16.

## Qué se generó

- `comun`: `LineaSolicitudesMedico`, `LineaEsperasMedico`, `LineaUsoRecurso`, `ValidadorEstadisticas` y `ProtocoloEstadisticas`.
- `servidor`: paquete `estadisticas` (`IEstadisticasService`, `EstadisticasService`, `IEstadisticasDAO`, `EstadisticasDAO`,
  `CalculadoraEstadisticas`, `DatoSolicitudMedico`, `EstadisticasException`), `red/OperacionesEstadisticas` y su registro en `Servidor.crear`.
- Pruebas: `ValidadorEstadisticasTest`, `LineasEstadisticasTest`, `ProtocoloEstadisticasTest`, `CalculadoraEstadisticasTest`,
  `EstadisticasServiceTest`, `EstadisticasDAOTest` (H2, con `BaseDatosEstadisticas`) y `OperacionesEstadisticasTest`.

## Qué he revisado yo

- La consulta SQL de `EstadisticasDAO`: solo `SELECT`, filtra por `id_medico` y no lee el DNI.
- Los cálculos de la calculadora con los casos de prueba (adherencia, días de espera, minutos por recurso).
- Que no se crean tablas ni códigos de error nuevos y que solo se toca `Servidor` fuera del paquete nuevo.
- `mvn verify` en verde en local.
