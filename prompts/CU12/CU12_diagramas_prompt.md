# CU12 · Diagramas de análisis y diseño (uso de IA)

**Herramienta:** Claude (asistente de IA)
**Fecha:** 06/12/2026
**Autor que revisa:** Héctor Espinosa Navarro

## Prompt utilizado
> Ahora genera los diagramas necesarios utilizando PlantUML, utiliza la rama correcta y genera los diagramas como los que están subidos a la wiki (imágenes). Estos diagramas son del CU12 tanto de análisis como de diseño. Pregúntame para cualquier duda y coméntame todo lo que vayas haciendo.

Contexto que se le dio al asistente:
- La profesora pide para cada caso de uso: análisis (diagrama de clases y de secuencia) y diseño (diagrama de clases, de secuencia y mockup).
- Seguir el formato de los diagramas de CU13 ya subidos (`docs/diagramas/CU13/`, PR #76) y enlazados en la wiki.
- Rama `feature/CU12-diagramas`.

## Decisiones que tomé cuando la IA preguntó
- Usar PlantUML 1.2024.7, la misma versión que en CU13.
- Organizar las secuencias como en CU13: una de análisis con los 4 flujos y una de diseño con el flujo de alta.
- Mover `CU12_Analisis.vpp` y `CU12_Analisis_Parte3.vpp` a `docs/diagramas/CU12/`.
- Llamar al control `GestorPacientes` (como en la issue #26 y en el código), no `GestorPaciente` como en los `.vpp`.

## Qué hizo la IA
- Leyó la especificación (`docs/casos-de-uso/CU12/`), las clases de CU12 de `comun` (`Paciente`, `EstadoPaciente`, `CampoPaciente`, `ValidadorPaciente`, `Protocolo`), `servidor` (`IPacienteService`, `PacienteService`, `PacienteDAO`, `CancelacionCitas`, `OperacionesPacientes`) y `cliente` (`GestorPacientesCliente`, `ServicioPacientes`, `ServicioPacientesSocket`, pantallas FXML), y los nombres de los diagramas de Visual Paradigm del equipo.
- Generó los 5 ficheros `.puml` y sus `.png` en `docs/diagramas/CU12/`.
- Preparó las secciones de CU12 para las páginas «Diagramas de Análisis» y «Diagramas de Diseño» de la wiki.

## Qué he revisado yo
- Que las clases, métodos e interfaces del diagrama de clases de diseño existen en el código y con esos nombres.
- Que la secuencia de diseño sigue el camino real de «Alta de paciente» (formulario → gestor → socket → servidor → MySQL) y los errores (validación, DNI o tarjeta duplicados y sin conexión).
- Que las clases de análisis (frontera, control y entidad) corresponden con el caso de uso y con los nombres acordados.
- Que la secuencia de análisis cubre alta, búsqueda, modificación y baja con FA-01 a FA-08 y RN-01 a RN-04.
- Que el mockup coincide con los campos de las pantallas JavaFX.
