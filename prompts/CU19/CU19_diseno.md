# CU19 · Diseño (uso de IA)

## Objetivo
Redactar el diseño de CU19 «Auditar actividades» a partir de la especificación y de los diagramas de análisis, con las decisiones de captura de eventos, tabla de auditoría y protocolo.

## Prompt de partida (resumen)
> Con la especificación de CU19 (`docs/casos-de-uso/CU19/`) y los diagramas de análisis en `docs/diagramas/CU19/`, escribe `docs/diseno/CU19/CU19_Diseno.md`: arquitectura en capas, modelo del evento de auditoría, catálogo de eventos, protocolo, captura central en el servidor y trazabilidad con las reglas RN-xx y los casos CP-CU19-nn. Recoge las decisiones nuevas (DEC-169 a DEC-173) y marca [supuesto] donde la especificación no diga nada.

## Qué se generó
- `docs/diseno/CU19/CU19_Diseno.md` con la arquitectura por capas, el catálogo de eventos (`CatalogoAuditoria`, `TipoAuditoria`), el modelo (`EventoAuditoria`, `FiltroAuditoria`, `PaginaEventos`), `ProtocoloAuditoria`, los servicios de servidor y cliente y la tabla de casos de prueba.
- Las decisiones DEC-169 a DEC-173 en `DECISIONS.md`, referenciadas desde el diseño.

## Qué he revisado yo
- Que las clases y operaciones del diseño existen en el código o son las que se van a crear, que la captura central en `ManejadorPeticiones` no audita operaciones públicas y que los [supuesto] están marcados.
