# CU15 · Diagramas de análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA con skill `diagramas-cu`), 09/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.
- **Caso de uso:** CU15 · Administrar listas de espera (`RF15`, It11, issue `#140`, sub-issues `#142` servidor y `#141` cliente).

## Prompt

> `/diagramas-cu CU15`
>
> A partir de la especificación de requisitos de CU15 (`docs/casos-de-uso/CU15/CU15_Administrar_listas_de_espera.pdf`), del código existente en el repositorio (`IPacienteService`, `ISolicitudService`, `ICitaService`, `IAgendaService`, `CodigoError`, `DatosCita`, `01_esquema.sql`), de los diagramas previos (`CU01` y `CU14`) y de las decisiones del proyecto (`DECISIONS.md`: DEC-039, DEC-044, DEC-057, DEC-063, DEC-081, DEC-083, DEC-087, DEC-088, DEC-089, DEC-094, DEC-109, DEC-117, DEC-119, DEC-122), genera en PlantUML los diagramas de análisis (diagrama de clases BCE con estereotipos frontera, control y entidad, y diagrama de secuencia de análisis) y los diagramas de diseño (diagrama de clases de diseño con interfaces y DTOs para `comun`, `servidor` y `cliente`, diagrama de secuencia de diseño y mockup de pantallas en Salt) para CU15 Administrar listas de espera, compilando los ficheros `.puml` y `.png` en `docs/diagramas/CU15/`.

## Qué hizo la IA

- Leyó la especificación de CU15, la arquitectura cliente-servidor del repositorio y los diagramas existentes (`CU01` y `CU14`), y generó y compiló los 5 ficheros `.puml` junto con sus imágenes `.png` en `docs/diagramas/CU15/`:
  - `analisis_clases_CU15.puml` / `.png`
  - `analisis_secuencia_CU15.puml` / `.png`
  - `diseno_clases_CU15.puml` / `.png`
  - `diseno_secuencia_CU15.puml` / `.png`
  - `diseno_mockup_CU15.puml` / `.png`
- Revisó visualmente las imágenes compiladas, corrigió la sintaxis de desplegables y numerales en el mockup Salt (`diseno_mockup_CU15.puml`) y ajustó el tamaño de compilación (`-DPLANTUML_LIMIT_SIZE=8192`) junto con los saltos de línea en `diseno_secuencia_CU15.puml` para evitar recortes en los bordes.

## Qué he revisado yo

- Que las clases de análisis (`PantallaListasEspera`, `FormularioEntradaEspera`, `DialogoCambiarPrioridad`, `DialogoAsignarHueco`, `GestorListasEspera`, `EntradaListaEspera`, `HuecoDisponible` y las entidades existentes de CU06, CU12, CU13 y CU14) y sus estereotipos BCE cubren el caso de uso completo.
- Que los diagramas de secuencia de análisis y diseño reflejan los 5 flujos básicos (`6.1` a `6.5`), los flujos alternativos y de excepción (`FA-01` a `FA-11`) y las reglas de negocio (`RN-01` a `RN-10`), incluyendo el enlace automático de solicitudes en `CitaService.asignarCita` (DEC-088) y la compensación ante conflicto concurrente (DEC-089).
- Que el diagrama de clases de diseño mantiene la separación en `comun`, `servidor` y `cliente`, reutiliza `IPacienteService`, `ISolicitudService`, `ICitaService` e `IAgendaService` sin modificar código ajeno y usa el protocolo TCP de DEC-039.
- Que el mockup Salt incluye la vista principal filtrable/ordenable, el detalle de la entrada y los diálogos de alta, cambio de prioridad, búsqueda/asignación de huecos y retirada lógica.
