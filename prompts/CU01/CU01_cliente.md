# CU01 · Implementación del cliente

- **Herramienta:** Claude (asistente de IA), 07/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.

## Prompt

> Desarrolla el caso de uso 01 siguiendo los diagramas del caso de uso. No tienes que crear los test, solamente el funcionamiento.

Aclaraciones y contexto dados al asistente:

- Implementar únicamente los módulos `comun` y `cliente` en la rama `feature/CU01-cliente`, siguiendo la especificación `docs/casos-de-uso/CU01/CU01_Gestionar_citas.pdf` y los diagramas de `docs/diagramas/CU01/` (`diseno_clases_CU01.puml`, `diseno_secuencia_CU01.puml`, `diseno_mockup_CU01.puml`).
- Diseñar el protocolo y los DTOs para que el servidor de CU01 pueda integrarse sobre la tabla `cita` existente de CU13.
- Seguir la arquitectura del proyecto (DEC-039, DEC-057, DEC-059, DEC-060 y DEC-099): pantallas JavaFX sin lógica, clase de control en `logica`, servicio por sockets y servicio en memoria, y reutilización de `ResultadoCitas`, `ExcepcionServicioCitas`, `TareaCitas`, `Protocolo` y `Respuesta`.
- Integrar la pantalla «Mis Citas» en la ventana del rol `paciente` junto a CU03 (`Mi historial de pruebas`), con `-Dradiodiagnostico.paciente` vacío por defecto.
- No crear pruebas unitarias en esta rama (las pruebas se desarrollan de forma cruzada según DEC-096).

## Qué se generó

- **Módulo `comun`**:
  - `CodigoError`: añadidos `CITA_NO_AUTORIZADA` y `SIN_DISPONIBILIDAD` en el bloque `// --- CU01 ---`.
  - `EstadoCitaPaciente`, `CitaPacienteDTO`, `ConfirmarCitaRequestDTO`, `SolicitudCambioRequestDTO`, `CancelarCitaRequestDTO` y `RespuestaCitaDTO` en `es.uclm.esi.iso2.comun.dominio`.
  - `ProtocoloCitasPaciente` en `es.uclm.esi.iso2.comun.protocolo` (`LISTAR_MIS_CITAS`, `CONFIRMAR_CITA`, `SOLICITAR_CAMBIO_CITA`, `CANCELAR_CITA_PACIENTE`).
- **Módulo `cliente`**:
  - En `servicio`: `IServicioCitasPaciente`, `ServicioCitasPacienteSocket`, `ServicioCitasPacienteEnMemoria` y `FabricaServicioCitasPaciente`.
  - En `logica`: `GestorCitasPacienteCliente`, `FormatosCitasPaciente` y `MensajesCitasPaciente`.
  - En `presentacion`: `PantallaMisCitas` y `FormularioCambioCita` con sus ficheros FXML (`PantallaMisCitas.fxml` y `FormularioCambioCita.fxml`), más la integración en `AplicacionCliente` y `cliente/pom.xml` para el rol `paciente` y la pantalla `miscitas`.

## Qué he revisado yo

- Correspondencia de clases, operaciones del protocolo, flujos (FP, FA-01 a FA-03, FE-01 a FE-04) y reglas de negocio (RN-01 a RN-04) con los diagramas y la especificación de CU01.
- Integración limpia tras fusionar `develop` (CU03) en `AplicacionCliente.java` y `cliente/pom.xml`, comprobando que no quedan conflictos y que `mvn -B verify` pasa en todos los módulos.
- Ejecución manual del cliente JavaFX en modo memoria con `-Dradiodiagnostico.rol=paciente`.
