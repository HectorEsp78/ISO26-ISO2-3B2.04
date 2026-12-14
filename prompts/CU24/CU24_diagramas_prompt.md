# CU24 · Diagramas de análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable:** Héctor Espinosa Navarro.

## Prompt

> una vez terminada la fase de Requisitos. Quiero que prosigas tú solo con la fase de análisis, luego la de diseño y te quedes ahí una vez terminada la de diseño, ¿vale? Para ver yo todo lo que has hecho y al final me des todos los comandos para subirlo todo, ¿vale? Quiero que generes las correspondientes ramas necesarias con la nomenclatura que llevamos de costumbre. Y al final me des los comandos para subir todo de una forma estructurada. Quiero que sigas el mismo procedimiento que hemos llevado hasta el momento con los otros casos de uso y ya está.

Contexto que se le dio al asistente:

- Diagramas por caso de uso según la DEC-094: análisis (clases BCE y secuencia) y diseño (clases, secuencia y mockup), en PlantUML, con el formato de CU16 y CU20.
- La especificación de CU24 y las decisiones DEC-164 a DEC-168, para que el diseño use los mismos nombres de clases, operaciones y errores.

## Qué se generó

Cinco ficheros `.puml` con su `.png` en `docs/diagramas/CU24/` (PlantUML 1.2026.10):

- `CU24_Analisis_Clases`: `PantallaCopiasSeguridad` (frontera), `GestorCopiasSeguridad` (control), `CopiaSeguridad` y `CarpetaCopias` (entidades) e `InterfazVolcadoBD` (frontera con el gestor de la base de datos), con las reglas de negocio en notas.
- `CU24_Analisis_Secuencia`: ver las copias y crear una copia, con los flujos alternativos FA-01 a FA-09.
- `CU24_Diseno_Clases`: paquetes `comun`, `servidor` y `cliente`.
- `CU24_Diseno_Secuencia`: crear una copia, desde el botón hasta `mysqldump`, con el cerrojo, el fichero `.parcial` y la publicación atómica.
- `CU24_Mockup`: la pestaña con copias, sin copias (con una copia en curso) y con un error.

El mockup usa `@startsalt` en lugar de `salt` dentro de `@startuml`, porque PlantUML 1.2026 ya no admite `title` antes de `salt`.

## Qué he revisado yo

[Pendiente: revisar que los diagramas cuadran con la especificación y con el documento de diseño.]
