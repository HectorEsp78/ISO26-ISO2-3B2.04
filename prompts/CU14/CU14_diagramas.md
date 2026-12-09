# CU14 · Diagramas de análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 08/12/2026.
- **Responsable:** [nombre del responsable].

## Prompt

> ahora quiero que, como hemos hecho con CU13 y CU22, hagas los diagramas de análisis y diseño del CU14 (Administrar agendas) […] análisis (clases BCE y secuencia) y diseño (clases, tres secuencias y dos mockups), en PlantUML

Contexto que se le dio al asistente:

- Diagramas por caso de uso según la DEC-094: análisis (clases BCE y secuencia) y diseño (clases, secuencia y mockup), en PlantUML, con el formato de CU13 y CU22.
- La especificación de CU14 y la decisión DEC-117 (la agenda es de un recurso, con integración blanda con CU13), además del código de CU13 para que los diagramas describan lo que de verdad se va a programar.
- Modelo completo acordado: `motivoBloqueo` y `observaciones`, agenda `CERRADA` que no se modifica y borrado de franjas no bloqueado por citas.

## Qué se generó

Ocho ficheros `.puml` con su `.png` en `docs/diagramas/CU14/`:

- `CU14_Analisis_Clases`: actores, frontera `IU_GestionAgendas`, control `GestorAgendas` y entidades `Agenda`, `FranjaAgenda`, `Recurso` y `Cita`.
- `CU14_Analisis_Secuencia`: consultar (6.1), crear (6.2), gestionar disponibilidad (6.3), cerrar/eliminar (6.4), consultar disponibilidad del médico (6.5) y la comprobación que hace CU13 (DEC-117), con sus flujos alternativos.
- `CU14_Diseno_Clases`: paquetes `comun`, `servidor` y `cliente`, con el modelo, `ProtocoloAgendas`, los errores de CU14, `IAgendaService`, `AgendaService`, `AgendaDAO`, `OperacionesAgendas`, la integración en `CitaService` y la estructura del cliente.
- `CU14_Diseno_Secuencia_agenda`: crear agenda, añadir franja, bloquear/desbloquear y cerrar/eliminar.
- `CU14_Diseno_Secuencia_disponibilidad`: consulta de solo lectura del médico (DEC-108).
- `CU14_Diseno_Secuencia_integracion`: `CitaService` comprueba la agenda antes de guardar la cita; `SIN_AGENDA` mantiene DEC-044 y `NO_DISPONIBLE` produce `FUERA_DE_AGENDA`.
- `CU14_Mockup_Agendas`: pantalla de administración con los formularios de agenda y de franja.
- `CU14_Mockup_Disponibilidad`: pantalla de consulta de disponibilidad del médico.

## Qué he revisado yo

Que las clases y operaciones de los diagramas existen en el código de CU13 con esos nombres o son las que se van a crear en CU14, que las entidades de análisis son las de CU13 y que la integración respeta DEC-117 sin modificar `Cita`, `DatosCita`, `ProtocoloCitas` ni la tabla `cita`.
