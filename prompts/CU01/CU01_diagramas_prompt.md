# CU01 · Diagramas de análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA), 01/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.

## Prompt

> A partir de la especificación de requisitos de CU01 (`docs/casos-de-uso/CU01/CU01_Gestionar_citas.pdf`), del código existente en el repositorio y de las decisiones del proyecto (`DECISIONS.md`, DEC-039, DEC-057, DEC-059, DEC-094), genera en PlantUML los diagramas de análisis (diagrama de clases BCE con estereotipos frontera, control y entidad, y diagrama de secuencia de análisis) y los diagramas de diseño (diagrama de clases de diseño con interfaces y DTOs para `comun`, `servidor` y `cliente`, diagrama de secuencia de diseño y mockup de las pantallas) para CU01 Gestionar citas del paciente, compilando los ficheros `.puml` y `.png` en `docs/diagramas/CU01/`.

## Qué hizo la IA

- Leyó la especificación de CU01 y la arquitectura cliente-servidor del repositorio y generó los 5 ficheros `.puml` junto con sus imágenes `.png` en `docs/diagramas/CU01/`:
  - `analisis_clases_CU01.puml` / `.png`
  - `analisis_secuencia_CU01.puml` / `.png`
  - `diseno_clases_CU01.puml` / `.png`
  - `diseno_secuencia_CU01.puml` / `.png`
  - `diseno_mockup_CU01.puml` / `.png`

## Qué he revisado yo

- Que las clases de análisis (`PantallaMisCitas`, `FormularioCambioCita`, `GestorCitasPaciente`, `Cita`, `SolicitudCambioCita`, `Paciente (CU12)` y `AgendaMedica (CU13)`) y sus estereotipos BCE cubren el caso de uso.
- Que los diagramas de secuencia de análisis y diseño reflejan el flujo principal (consulta de citas), los flujos alternativos (FA-01 confirmar, FA-02 solicitar cambio, FA-03 cancelar) y los flujos de excepción (FE-01 a FE-04) junto con las reglas RN-01 a RN-04.
- Que el diagrama de clases de diseño mantiene la separación en los módulos `comun`, `servidor` y `cliente` y usa el protocolo TCP definido en DEC-039.
- Que el mockup incluye el listado de citas, el formulario de cambio de fecha/hora y el diálogo modal de confirmación de cancelación.
