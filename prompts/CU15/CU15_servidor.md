# CU15 · Implementación del servidor (uso de IA)

- **Herramienta:** Claude (asistente de IA), 10/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.
- **Caso de uso:** CU15 · Administrar listas de espera (`RF15`, It11, issue `#140`, sub-issue `#142` servidor).

## Prompt

> Puedes hacer el codigo del servidor?
>
> Primero revisa que todo el codigo este listo y sea funcional para la pr, despues mete el prompt y dame el texto de la pr

Contexto y decisiones aplicadas:

- Implementar el módulo `servidor` de CU15 (Administrar listas de espera) en la rama `feature/CU15-servidor`, siguiendo `docs/casos-de-uso/CU15/CU15_Administrar_listas_de_espera.pdf` y los diagramas de `docs/diagramas/CU15/` (`diseno_clases_CU15.puml` y `diseno_secuencia_CU15.puml`).
- Reutilizar el contrato compartido en `comun` (integrado en PR `#151`: `EntradaListaEspera`, `EstadoListaEspera`, DTOs, `CodigoError` y `ProtocoloListasEspera`) y las interfaces de servicio existentes `IPacienteService` (CU12), `ISolicitudService` (CU06), `ICitaService` (CU13) e `IAgendaService` (CU14) sin modificar el código interno de otros casos de uso.
- Añadir la tabla `lista_espera` en `servidor/src/main/resources/sql/01_esquema.sql` compatible con MySQL y H2 en modo MySQL (`DEC-031`, `DEC-092` y `DEC-093`).
- Distinguir en `consultarHuecos` entre días sin agenda (respaldo horario `DEC-044`), días con agenda `CERRADA` (0 huecos) y días con agenda `ABIERTA` (solo franjas `DISPONIBLE`, `DEC-117` y `DEC-122`), descontando citas `PROGRAMADA` de recurso y paciente (RN-06).
- Garantizar la asignación atómica con enlace a solicitud mediante `ICitaService.asignarCita` (`DEC-088`) y compensación con `ICitaService.cancelarCita` (`DEC-089`) ante conflicto concurrente en lista de espera (RN-07).
- No crear pruebas unitarias en esta rama (pruebas cruzadas según `DEC-096`).

## Qué se generó

- `servidor/src/main/resources/sql/01_esquema.sql`: tabla `lista_espera` en la sección de CU15.
- `servidor.listasespera`: `ListaEsperaException`, `IListaEsperaDAO`, `ListaEsperaDAO`, `IListaEsperaService` y `ListaEsperaService`.
- `servidor.red`: `OperacionesListasEspera` con el registro de `LISTAR_ESPERA`, `REGISTRAR_ESPERA`, `CAMBIAR_PRIORIDAD_ESPERA`, `CONSULTAR_HUECOS_ESPERA`, `ASIGNAR_HUECO_ESPERA` y `RETIRAR_ESPERA`.
- `servidor.Servidor`: instanciación de `ListaEsperaDAO` y `ListaEsperaService`, registro en `ManejadorPeticiones` y exposición de `listasEspera()`.

## Qué he revisado yo

- Coherencia exacta entre el protocolo esperado por `ServicioListasEsperaSocket` (`cliente`) y las 6 operaciones registradas en `OperacionesListasEspera` (`servidor`): número de argumentos, orden de campos, códigos de error y formatos ISO.
- Que `ListaEsperaService` cubre los 5 flujos básicos (`6.1` a `6.5`), los flujos alternativos (`FA-01` a `FA-10`) y las reglas de negocio (`RN-01` a `RN-10`), incluyendo el manejo de agendas cerradas frente a respaldo `DEC-044` y la compensación ante conflicto concurrente.
- Que `mvn -B verify` pasa en verde en todos los módulos (`comun`: 294 tests, `servidor`: 812 tests incluyendo `ScriptSqlTest` en H2, `cliente`: 628 tests) cumpliendo la cobertura JaCoCo ≥ 75 % en los tres módulos.
