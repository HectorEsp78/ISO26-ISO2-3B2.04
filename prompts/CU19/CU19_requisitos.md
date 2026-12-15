# CU19 · Requisitos: especificación e issues (#245, #247, #248)

- **Herramienta:** opencode (asistente de IA), 15/12/2026.
- **Responsable:** Pablo Pardo Sánchez.

## Prompt

> Vamos a planificar el CU19. Empezamos por requisitos.

Contexto que se le dio al asistente:

- La planificación (`Nueva_Planificacion_PUD.docx`, It21 y 30 h), la especificación de CU21 como plantilla, `DECISIONS.md`, `Guia_rapida_versionado.md` y las issues #245, #247 y #248.

## Qué hizo la IA

- Redactó la especificación de CU19 Auditar actividades (`docs/casos-de-uso/CU19/CU19_Auditar_actividades.docx` y `.pdf`) y los textos de las tres issues.
- Dejó las decisiones nuevas (captura de eventos, tabla de auditoría y protocolo) para la fase de Diseño; en Requisitos solo se referencian las decisiones existentes.

## Qué he revisado yo

- El alcance de eventos auditados (escrituras, accesos a datos clínicos e intentos fallidos/denegados), la exclusión de la exportación y la retención indefinida del registro.
- Los supuestos van marcados entre corchetes en la especificación (por ejemplo, el acta pendiente de enlazar).
