# CU07 · Implementación del cliente (uso de IA)

- **Herramienta:** Claude (asistente de IA), 12/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.
- **Caso de uso:** CU07 · Prescribir prueba de seguimiento (`RF07`, It15, Bloque 3, rama `feature/CU07-cliente`).

## Prompt

> Desarrolla el cliente del cu07
>
> No tienes que crear test, solamente el codigo
>
> *(Ajustes posteriores durante la prueba manual)*:
> - Corregir carga de `PantallaSeguimientos.fxml` (`fx:controller`).
> - Hacer que el botón «Ver detalle» abra una ventana modal con la ficha completa del seguimiento y la tabla de ciclos/solicitudes generadas en CU06.

Aclaraciones y contexto aplicados:

- Implementar únicamente los módulos `comun` y `cliente` en la rama `feature/CU07-cliente`, siguiendo la especificación `docs/casos-de-uso/CU07/CU07_Prescribir_prueba_de_seguimiento.pdf` y los diagramas de `docs/diagramas/CU07/`.
- Definir el contrato compartido en `comun` (códigos de error, dominio/DTOs, validador y protocolo TCP) para que `feature/CU07-servidor` pueda implementarlo directamente sin romper dependencias.
- Seguir la arquitectura del proyecto (DEC-039, DEC-057, DEC-059 y DEC-060): pantallas JavaFX sin lógica de negocio, clase de control en `logica`, servicio por sockets y servicio en memoria con datos de ejemplo, reutilizando `LISTAR_TIPOS_PRUEBA_ACTIVOS` de `ProtocoloSolicitudes`.
- Integrar la pantalla «Seguimientos (CU07)» como pestaña en el menú del rol `medico` y como pantalla directa `-Dradiodiagnostico.pantalla=seguimientos` en `AplicacionCliente` y `cliente/pom.xml`.
- No crear pruebas unitarias en esta rama (las pruebas se desarrollan de forma cruzada según DEC-096).

## Qué se generó

- **Módulo `comun`**:
  - `CodigoError`: añadidas las constantes `SEGUIMIENTO_NO_ENCONTRADO`, `SEGUIMIENTO_NO_MODIFICABLE`, `PERIODICIDAD_NO_VALIDA` y `VIGENCIA_NO_VALIDA` en el bloque `// --- CU07 ---`.
  - `UnidadPeriodicidad`, `EstadoSeguimiento`, `PrescripcionSeguimiento`, `CicloSeguimiento`, `PrescribirSeguimientoRequestDTO`, `FiltroSeguimientosDTO`, `FinalizarSeguimientoRequestDTO`, `DetalleSeguimientoDTO` y `ValidadorSeguimiento` en `es.uclm.esi.iso2.comun.dominio`.
  - `ProtocoloSeguimientos` en `es.uclm.esi.iso2.comun.protocolo` (`PRESCRIBIR_SEGUIMIENTO`, `BUSCAR_SEGUIMIENTOS`, `OBTENER_SEGUIMIENTO`, `FINALIZAR_SEGUIMIENTO`).
- **Módulo `cliente`**:
  - En `servicio`: `IServicioSeguimientos`, `ExcepcionServicioSeguimientos`, `ServicioSeguimientosSocket`, `ServicioSeguimientosEnMemoria` y `FabricaServicioSeguimientos`.
  - En `logica`: `GestorSeguimientosCliente`, `ResultadoSeguimiento`, `FormatosSeguimientos` y `MensajesSeguimientos`.
  - En `presentacion`: `PantallaSeguimientos` (+ `PantallaSeguimientos.fxml` y ficha modal de detalle), `FormularioPrescripcionSeguimiento`, `DialogoFinalizarSeguimiento` y la integración en `AplicacionCliente` y `cliente/pom.xml`.

## Qué he revisado yo

- Correspondencia de clases, operaciones del protocolo, flujos básicos (`6.1` a `6.4`), flujos alternativos (`FA-01` a `FA-11`) y reglas de negocio (`RN-01` a `RN-11`) con la especificación y los diagramas de CU07.
- Ejecución manual del cliente JavaFX en modo memoria en la pantalla `seguimientos` y dentro del menú del rol `medico`, probando consulta/filtrado, ficha modal de detalle, nueva prescripción y finalización anticipada.
- Que `mvn -B verify` compila y pasa los tests existentes y la comprobación de cobertura JaCoCo en `comun`, `servidor` y `cliente`, sin modificar `servidor`.
