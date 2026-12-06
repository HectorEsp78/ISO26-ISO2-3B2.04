# CU06 · Diagramas de análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 04/12/2026
- **Responsable:** Pablo Pardo Sánchez

## Prompt

> La profesora pide, para cada caso de uso, un diagrama de clases de análisis y uno de secuencia de análisis (frontera, control y entidad) y, en diseño, diagramas de clases con interfaces y DTO, de secuencia y el mockup de la pantalla. Genera esos diagramas para CU06 Solicitar prueba diagnóstica en PlantUML, a partir del código ya fusionado en develop (comun, servidor y cliente de CU06) y de las decisiones DEC-081 a DEC-090.

## Qué hizo la IA
- Leyó las clases de CU06 (`ISolicitudService`, `SolicitudService`, `SolicitudDAO`, `CatalogoPruebas`, `OperacionesSolicitudes`, `ProtocoloSolicitudes`, `Solicitud`, `DatosSolicitud`, `ValidadorSolicitud`, `GestorSolicitudesCliente`, `ServicioSolicitudes`, `PantallaSolicitudes` y su FXML) y generó los 5 ficheros `.puml` y sus `.png`.

## Qué he revisado yo
- Que las clases, métodos e interfaces del diagrama de clases existen en el código y con esos nombres.
- Que la secuencia de diseño sigue el camino real de «Crear solicitud» (pantalla → tarea → gestor → socket → servidor → MySQL) y los errores.
- Que las clases de análisis (frontera, control y entidad) corresponden con el caso de uso.
- Que la secuencia de análisis cubre cargar el catálogo, mostrar los requisitos, registrar la solicitud y consultarla con las reglas RN-01 a RN-09.
- Que el mockup coincide con los campos de la pantalla JavaFX.
