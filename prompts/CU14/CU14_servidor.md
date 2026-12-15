# CU14 · Servidor · Prompt e implementación

## Objetivo
Implementar el servidor de CU14 «Administrar agendas» (issue de CU14): modelo de agenda por
recurso, persistencia, servicio, operaciones de red y su integración con CU13, sin tocar las
tablas ni el código de citas más allá de la comprobación acordada.

## Prompt de partida (resumen)
> Implementa el servidor de CU14 siguiendo los diagramas de `docs/diagramas/CU14/` y la
> especificación: `Agenda`, `FranjaAgenda` y `Recurso` en `comun` con `ProtocoloAgendas` y los
> errores del CU14; en `servidor`, `IAgendaService`, `AgendaService`, `AgendaDAO` y
> `OperacionesAgendas`; en `CitaService`, comprueba la agenda antes de guardar la cita (DEC-117:
> `SIN_AGENDA` mantiene DEC-044 y `NO_DISPONIBLE` produce `FUERA_DE_AGENDA`). Datos con script SQL y
> pruebas JUnit con H2, sin Mockito.

## Implementación realizada
- `comun`: entidades de agenda y franja, `ProtocoloAgendas` y códigos de error de CU14.
- `servidor`: paquete de agendas (`AgendaService`, `AgendaDAO`, `OperacionesAgendas`), registro en
  `Servidor` y la integración con `CitaService` (DEC-117).
- Pruebas: `AgendaDAOTest`, `AgendaServicePruebasCU14Test`, `AgendaServiceTest` y
  `CitaServiceAgendaPruebasCU14Test`.

## Verificación
`mvn verify` con el umbral de ramas del proyecto (≥ 75 %, DEC-033 / DEC-060).
