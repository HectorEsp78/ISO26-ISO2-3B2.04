# CU01 · Implementación del servidor (uso de IA)

- **Herramienta:** Antigravity (asistente de IA), 07/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.

## Prompt

> Desarrolla la parte del servidor igual que has desarrollado la del cliente, también han habido algunos cambios, el que te interesa es el cambio en el método `abrirMenuPaciente`, revísalo con antelación.

Contexto y decisiones aplicadas:

- Implementar el módulo `servidor` de CU01 (Gestionar citas del paciente) en la rama `feature/CU01-servidor`, siguiendo `docs/diagramas/CU01/diseno_clases_CU01.puml`, `diseno_secuencia_CU01.puml` y `docs/casos-de-uso/CU01/CU01_Gestionar_citas.pdf`.
- Revisar previamente los cambios recientes en `develop` (integración de CU02 en `AplicacionCliente.abrirMenuPaciente` y `Servidor.java`) para garantizar compatibilidad sin modificar código de otros casos de uso.
- Integrar la persistencia sobre la tabla `cita` de CU13 sin alterar sus columnas ni sus estados, añadiendo únicamente tablas auxiliares propias de CU01 (`cita_estado_paciente` y `solicitud_cambio`) compatibles con MySQL y H2 (`DEC-092` y `DEC-093`).
- Reutilizar `ProtocoloCitasPaciente`, `CodigoError` y DTOs de `comun`, `IPacienteService` (CU12), `ICitaService` y `CitaException` (CU13), `FabricaConexiones` y `ManejadorPeticiones` (`DEC-039`, `DEC-057`, `DEC-089` y `DEC-091`).
- No crear pruebas unitarias en esta rama (pruebas cruzadas según `DEC-096`).

## Qué se generó

- `servidor/src/main/resources/sql/01_esquema.sql`: tablas `cita_estado_paciente` y `solicitud_cambio` en la sección de CU01.
- `servidor.citaspaciente`: `CitaEntity`, `SolicitudCambioEntity`, `ICitaPacienteRepository`, `CitaPacienteDAO`, `ICitaPacienteService` y `CitaPacienteServiceImpl`.
- `servidor.red`: `OperacionesCitasPaciente` con el registro de `LISTAR_MIS_CITAS`, `CONFIRMAR_CITA`, `SOLICITAR_CAMBIO_CITA` y `CANCELAR_CITA_PACIENTE`.
- `servidor.Servidor`: instanciación de `CitaPacienteDAO` y `CitaPacienteServiceImpl`, registro en `ManejadorPeticiones` y exposición de `citasPaciente()`.

## Qué he revisado yo

- Que `AplicacionCliente.abrirMenuPaciente` tras la integración de CU02 ya conecta `FabricaServicioCitasPaciente` con el servidor por sockets sin requerir cambios en `cliente` ni en `comun`.
- Que `CitaPacienteDAO` lee `cita` junto con `tipo_prueba` y `recurso`, mapea los estados de CU13 (`PROGRAMADA`/`CANCELADA`/`REALIZADA`) + `cita_estado_paciente` a `EstadoCitaPaciente`, y persiste los cambios de estado y solicitudes de cambio de forma transaccional.
- Que `CitaPacienteServiceImpl` aplica RN-01 a RN-04, valida horario laboral (DEC-044), motivo ≤ 250 caracteres y disponibilidad, y coordina la cancelación con `ICitaService.cancelarCita` para liberar hueco y solicitud enlazada (DEC-089).
- `mvn -B verify` en verde en local (`comun`: 241 tests, `servidor`: 574 tests incluyendo `ScriptSqlTest` con el nuevo esquema en H2, `cliente`: 446 tests) y cobertura JaCoCo cumplida en todos los módulos.
