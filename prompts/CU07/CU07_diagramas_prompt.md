# CU07 · Diagramas de análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA con skill `diagramas-cu`), 12/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.
- **Caso de uso:** CU07 · Prescribir prueba de seguimiento (`RF07`, It15, Bloque 3).

## Prompt

> `/diagramas-cu CU07`
>
> A partir de la especificación de requisitos de CU07 (`docs/casos-de-uso/CU07/CU07_Prescribir_prueba_de_seguimiento.pdf`), del código existente en el repositorio (`ISolicitudService`, `ICatalogoPruebas`, `IPacienteService`, `PlanificadorAvisos`, `CodigoError`, `Solicitud`, `ValidadorSolicitud`), de los diagramas previos (`CU15`) y de las decisiones del proyecto (`DECISIONS.md`: DEC-039, DEC-047, DEC-055, DEC-057, DEC-059, DEC-072, DEC-081, DEC-082, DEC-083, DEC-094, DEC-095, DEC-098, DEC-105), genera en PlantUML los diagramas de análisis (diagrama de clases BCE con estereotipos frontera, control y entidad, y diagrama de secuencia de análisis) y los diagramas de diseño (diagrama de clases de diseño con interfaces y DTOs para `comun`, `servidor` y `cliente`, diagrama de secuencia de diseño y mockup de pantallas en Salt) para CU07 Prescribir prueba de seguimiento, compilando los ficheros `.puml` y `.png` en `docs/diagramas/CU07/`.

## Qué hizo la IA

- Leyó la especificación de CU07, la arquitectura cliente-servidor del repositorio y los diagramas existentes (`CU15`), y generó y compiló los 5 ficheros `.puml` junto con sus imágenes `.png` en `docs/diagramas/CU07/`:
  - `analisis_clases_CU07.puml` / `.png`
  - `analisis_secuencia_CU07.puml` / `.png`
  - `diseno_clases_CU07.puml` / `.png`
  - `diseno_secuencia_CU07.puml` / `.png`
  - `diseno_mockup_CU07.puml` / `.png`
- Revisó visualmente todas las imágenes compiladas, ajustó la dirección del diagrama de clases de análisis (`top to bottom direction`) y compiló con `-DPLANTUML_LIMIT_SIZE=16384` para evitar recortes en los bordes.

## Qué he revisado yo

- Que las clases de análisis (`PantallaSeguimientos`, `FormularioPrescripcionSeguimiento`, `DialogoFinalizarSeguimiento`, `GestorSeguimientos`, `PlanificadorSeguimientos`, `PrescripcionSeguimiento`, `CicloSeguimiento` y las entidades colaboradoras de CU06 y CU12) y sus estereotipos BCE cubren el caso de uso completo.
- Que los diagramas de secuencia de análisis y diseño reflejan los 4 flujos básicos (`6.1` a `6.4`), los flujos alternativos y de excepción (`FA-01` a `FA-11`) y las reglas de negocio (`RN-01` a `RN-11`), incluida la generación automática idempotente por temporizador.
- Que el diagrama de clases de diseño mantiene la separación en `comun`, `servidor` y `cliente`, reutiliza `IPacienteService`, `ICatalogoPruebas` e `ISolicitudService` sin modificar código ajeno y expone `ISeguimientoService` para facilitar la integración con CU05.
- Que el mockup Salt incluye la vista principal filtrable, el detalle con solicitudes generadas, el formulario de nueva prescripción (con requisitos del tipo de prueba, periodicidad y vigencia) y el diálogo de finalización anticipada.
