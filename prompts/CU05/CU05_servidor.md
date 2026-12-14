# CU05 · Servidor · Prompt e implementación

## Objetivo
Implementar la consulta de seguimientos del paciente en `comun` y `servidor` (issue #214),
reutilizando CU07, CU12 y CU13 sin modificar su código ni el esquema de base de datos.

## Prompt de partida (resumen)
> Implementa el servidor de CU05 «Consultar pruebas de seguimiento» siguiendo
> `docs/diseno/CU05/CU05_Diseno.md` y DEC-143 a DEC-146: protocolo propio, DTOs en `comun`,
> servicio y DAO de solo lectura en `servidor.seguimientos`, operaciones de red y registro en
> `Servidor.crear`. La revisión vigente es el ciclo de mayor `numeroCiclo` cuya solicitud no esté
> `REALIZADA` ni `CANCELADA`. Añade pruebas JUnit con H2 y mantén la cobertura de ramas ≥ 75 %.

## Implementación realizada

### `comun`
- `dominio/CitaProximaRevision`: cita de la revisión vigente.
- `dominio/SeguimientoPaciente`: prescripción de CU07 + tipo de prueba, fecha mostrada, última
  realización, estado de revisión y cita próxima.
- `dominio/RevisionSeguimiento`: ciclo, estado de solicitud, cita y nombre del recurso.
- `dominio/DetalleSeguimientoPaciente`: seguimiento + revisiones.
- `dominio/EstadoRevisionSeguimiento`: `NO_GENERADA`, `SIN_CITA`, `PENDIENTE_DE_CITA`,
  `CON_CITA`, `FINALIZADO`.
- `dominio/ValidadorConsultaSeguimientos`: valida DNI e `idSeguimiento`.
- `protocolo/ProtocoloConsultaSeguimientos`: operaciones
  `CONSULTAR_SEGUIMIENTOS_PACIENTE;dni` y `OBTENER_SEGUIMIENTO_PACIENTE;dni;id`,
  serialización de 21 campos por seguimiento y 9 por revisión, y lectura inversa.

### `servidor`
- `seguimientos/DatosConsultaSeguimiento`: tipo de prueba, última realización y revisiones.
- `seguimientos/IConsultaSeguimientosDAO` y `ConsultaSeguimientosDAO`: solo `SELECT` sobre
  `prescripcion_seguimiento`, `ciclo_seguimiento`, `solicitud`, `cita`, `prueba` y
  `tipo_prueba`; los recursos se resuelven en el servicio con CU13.
- `seguimientos/ConsultaSeguimientosException`: código de error y detalle.
- `seguimientos/IConsultaSeguimientosService` y `ConsultaSeguimientosService`: validación del
  paciente, revisión vigente, estado de la revisión, cita próxima y orden del listado.
- `red/OperacionesConsultaSeguimientos`: valida argumentos y traduce errores al protocolo.
- `Servidor.crear`: registra las operaciones y expone el servicio.

## Decisiones aplicadas
- La revisión vigente y los estados siguen DEC-145.
- No se lee la tabla `recurso` desde CU05: se usa `ICitaService.listarRecursos()` (DEC-143).
- No se añaden tablas ni códigos de error.
- Pendiente alinear RN-06, R15 y R19 de la ficha con DEC-145 antes de cerrar la implementación.

## Verificación
`mvn.cmd -pl comun,servidor -am verify` → `EXIT=0`.
Cobertura de ramas: `comun` 83,8 % y `servidor` 83,2 % (mínimo 75 %).
