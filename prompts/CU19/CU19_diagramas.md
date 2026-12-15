# CU19 · Diagramas de análisis y diseño (uso de IA)

## Objetivo
Generar los diagramas PlantUML de análisis y diseño de CU19 en `docs/diagramas/CU19/`, con el formato común de los diagramas del proyecto (DEC-094).

## Prompt de partida (resumen)
> Haz los diagramas de CU19 (Auditar actividades) como en los CU anteriores: análisis (clases BCE y secuencia) y diseño (clases, secuencia y mockup), en PlantUML. Usa la especificación de CU19, el diseño y el código ya escrito para que los diagramas describan lo que de verdad se programa.

## Qué se generó
Cinco diagramas con su `.puml` y su `.png` en `docs/diagramas/CU19/`:
- `CU19_Analisis_Clases` y `CU19_Analisis_Secuencia`.
- `CU19_Diseno_Clases` y `CU19_Diseno_Secuencia`.
- `CU19_Mockup`.

## Qué he revisado yo
- Que las clases y operaciones de los diagramas existen en el código (servidor, comun y cliente) y que el mockup coincide con la pantalla `PantallaAuditoria`.
