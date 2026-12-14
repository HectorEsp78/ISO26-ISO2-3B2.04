# CU07 · Implementación del servidor (uso de IA)

- **Herramienta:** Claude (asistente de IA), 12/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.
- **Caso de uso:** CU07 · Prescribir prueba de seguimiento (`RF07`, It15, Bloque 3, rama `feature/CU07-servidor`).

## Prompt

> Ahora desarrolla la parte del servidor
>
> *(Sin crear pruebas unitarias nuevas en esta rama; se incorporan en pruebas cruzadas según DEC-096).*

Aclaraciones y contexto aplicados:

- Implementar el servidor de CU07 siguiendo la especificación `docs/casos-de-uso/CU07/CU07_Prescribir_prueba_de_seguimiento.pdf` y los diagramas de `docs/diagramas/CU07/` (`diseno_clases_CU07.puml` y `diseno_secuencia_CU07.puml`).
- Reutilizar el contrato compartido en `comun` de `feature/CU07-cliente` (idéntico bit a bit para evitar conflictos al integrar en `develop`).
- Añadir las tablas `prescripcion_seguimiento` y `ciclo_seguimiento` en `servidor/src/main/resources/sql/01_esquema.sql` compatibles con MySQL y H2 (DEC-092 y DEC-093), garantizando idempotencia por clave primaria compuesta `(id_seguimiento, numero_ciclo)` (RN-08).
- Implementar el paquete `es.uclm.esi.iso2.servidor.seguimientos` (`ISeguimientoService`, `SeguimientoService`, `ISeguimientoDAO`, `SeguimientoDAO`, `SeguimientoException`, `PlanificadorSeguimientos`) y el adaptador de protocolo `OperacionesSeguimientos` en `es.uclm.esi.iso2.servidor.red`.
- Reutilizar `IPacienteService` (CU12), `ICatalogoPruebas` (CU06) e `ISolicitudService` (CU06) sin modificar código ajeno, y exponer `ISeguimientoService.listarSeguimientosPaciente(dni)` y `Servidor.seguimientos()` para facilitar la integración con CU05.

## Qué se generó

- **Base de datos (`01_esquema.sql`)**: tablas `prescripcion_seguimiento` y `ciclo_seguimiento` con restricciones `CHECK`, clave primaria compuesta de ciclos e índices de consulta.
- **Paquete `servidor.seguimientos`**:
  - `ISeguimientoService` y `SeguimientoService` (prescripción con validación completa, búsqueda/filtrado, detalle con ciclos, revisión periódica idempotente con auto-finalización por límite de revisiones, fecha fin o baja de paciente, finalización anticipada lógica y consulta por paciente para CU05).
  - `ISeguimientoDAO` y `SeguimientoDAO` (JDBC puro sobre `FabricaConexiones`).
  - `PlanificadorSeguimientos` (`AutoCloseable`, `ScheduledExecutorService` de un hilo demonio al arrancar y cada hora, siguiendo el patrón de `PlanificadorAvisos` de CU02).
  - `SeguimientoException`.
- **Red e integración**: `OperacionesSeguimientos` (`PRESCRIBIR_SEGUIMIENTO`, `BUSCAR_SEGUIMIENTOS`, `OBTENER_SEGUIMIENTO`, `FINALIZAR_SEGUIMIENTO`) y registro + arranque/cierre del planificador en `Servidor.java`.

## Qué he revisado yo

- Coherencia exacta entre `OperacionesSeguimientos` y `ProtocoloSeguimientos` de `comun` / `feature/CU07-cliente`.
- Que el script `01_esquema.sql` es compatible con MySQL y H2 (`ScriptSqlTest` en verde).
- Que `mvn -B clean verify` compila y pasa todos los tests existentes y la comprobación de cobertura JaCoCo (≥ 75 %) en `comun`, `servidor` y `cliente`.
