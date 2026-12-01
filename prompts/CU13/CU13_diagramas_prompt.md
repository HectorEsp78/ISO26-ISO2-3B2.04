# CU13 · Diagramas de análisis y diseño (uso de IA)

**Herramienta:** Claude (asistente de IA)
**Fecha:** 30/11/2026
**Autor que revisa:** Álvaro Braojos Martín

## Prompt utilizado
> La profesora pide, para cada caso de uso, un diagrama de clases de análisis y uno de secuencia de análisis (frontera, control y entidad) y, en diseño, diagramas de clases con interfaces y DTO, de secuencia y el mockup de la pantalla. Genera esos diagramas para CU13 Gestionar citas médicas en PlantUML, a partir del código ya fusionado en develop (comun, servidor y cliente de CU13) y de las decisiones DEC-062 a DEC-067.

## Qué hizo la IA
- Leyó las clases de CU13 (`ICitaService`, `CitaService`, `CitaDAO`, `OperacionesCitas`, `ProtocoloCitas`, `Cita`, `DatosCita`, `GestorCitasCliente`, `ServicioCitas`, pantallas FXML) y generó los 5 ficheros `.puml` y sus `.png`.

## Qué he revisado yo
- Que las clases, métodos e interfaces del diagrama de clases existen en el código y con esos nombres.
- Que la secuencia de diseño sigue el camino real de «Asignar cita» (pantalla → gestor → socket → servidor → MySQL) y los errores.
- Que las clases de análisis (frontera, control y entidad) corresponden con el caso de uso.
- Que la secuencia de análisis cubre asignar, buscar, reprogramar y cancelar con las reglas RN-01 a RN-08.
- Que el mockup coincide con los campos de las pantallas JavaFX.
