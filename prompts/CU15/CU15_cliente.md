# CU15 · Implementación del cliente

- **Herramienta:** Claude (asistente de IA), 09/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.
- **Caso de uso:** CU15 · Administrar listas de espera (`RF15`, It11, issue `#140`, sub-issue `#141` cliente).

## Prompt

> Desarrolla la parte del cliente del caso de uso 15, sigue el diseño definido en la especificacion de requisitos y diagramas(analisis y diseño)
>
> No tienes que escribir pruebas unitarias, solamente el codigo del cliente funcional

Aclaraciones y contexto aplicados:

- Implementar únicamente los módulos `comun` y `cliente` en la rama `feature/CU15-cliente`, siguiendo la especificación `docs/casos-de-uso/CU15/CU15_Administrar_listas_de_espera.pdf` y los diagramas de `docs/diagramas/CU15/` (`analisis_clases_CU15.puml`, `analisis_secuencia_CU15.puml`, `diseno_clases_CU15.puml`, `diseno_secuencia_CU15.puml`, `diseno_mockup_CU15.puml`).
- Definir el contrato compartido en `comun` (códigos de error, dominio/DTOs y protocolo TCP) para que `feature/CU15-servidor` pueda implementarlo directamente sin romper dependencias.
- Seguir la arquitectura del proyecto (DEC-039, DEC-057, DEC-059 y DEC-060): pantallas JavaFX sin lógica de negocio, clase de control en `logica`, servicio por sockets y servicio en memoria con datos de ejemplo, reutilizando `LISTAR_TIPOS_PRUEBA` y `LISTAR_RECURSOS` de `ProtocoloCitas`.
- Integrar la pantalla «Listas de espera (CU15)» como pestaña en el menú del rol `administrativo` y como pantalla directa `-Dradiodiagnostico.pantalla=listasespera` en `AplicacionCliente` y `cliente/pom.xml`.
- No crear pruebas unitarias en esta rama (las pruebas se desarrollan de forma cruzada según DEC-096).

## Qué se generó

- **Módulo `comun`**:
  - `CodigoError`: añadidas las constantes `ENTRADA_ESPERA_NO_ENCONTRADA`, `ENTRADA_ESPERA_DUPLICADA`, `ENTRADA_ESPERA_NO_MODIFICABLE`, `PRIORIDAD_SIN_CAMBIO` y `SIN_HUECOS_DISPONIBLES` en el bloque `// --- CU15 ---`.
  - `EstadoListaEspera`, `EntradaListaEspera`, `AltaListaEsperaRequestDTO`, `CambiarPrioridadRequestDTO`, `AsignarHuecoRequestDTO`, `RetirarEntradaRequestDTO`, `FiltroListaEsperaDTO`, `HuecoDisponibleDTO` y `AsignacionHuecoResponseDTO` en `es.uclm.esi.iso2.comun.dominio`.
  - `ProtocoloListasEspera` en `es.uclm.esi.iso2.comun.protocolo` (`LISTAR_ESPERA`, `REGISTRAR_ESPERA`, `CAMBIAR_PRIORIDAD_ESPERA`, `CONSULTAR_HUECOS_ESPERA`, `ASIGNAR_HUECO_ESPERA`, `RETIRAR_ESPERA`).
- **Módulo `cliente`**:
  - En `servicio`: `IServicioListasEspera`, `ExcepcionServicioListasEspera`, `ServicioListasEsperaSocket`, `ServicioListasEsperaEnMemoria` y `FabricaServicioListasEspera`.
  - En `logica`: `GestorListasEsperaCliente`, `ResultadoListaEspera`, `FormatosListasEspera` y `MensajesListasEspera`.
  - En `presentacion`: `TareaListasEspera`, `PantallaListasEspera`, `FormularioEntradaEspera`, `DialogoCambiarPrioridad` y `DialogoAsignarHueco` con sus respectivos ficheros FXML (`PantallaListasEspera.fxml`, `FormularioEntradaEspera.fxml`, `DialogoCambiarPrioridad.fxml`, `DialogoAsignarHueco.fxml`), más la integración en `AplicacionCliente` y `cliente/pom.xml`.

## Qué he revisado yo

- Correspondencia de clases, operaciones del protocolo, flujos básicos (`6.1` a `6.5`), flujos alternativos (`FA-01` a `FA-11`) y reglas de negocio (`RN-01` a `RN-10`) con la especificación y los diagramas de CU15.
- Que `mvn -B verify` compila y pasa todos los tests existentes y la comprobación de cobertura JaCoCo (≥ 75 %) en `comun`, `servidor` y `cliente`, sin modificar `servidor`.
- Ejecución manual del cliente JavaFX en modo memoria en la pantalla `listasespera` y dentro del menú del rol `administrativo`.
