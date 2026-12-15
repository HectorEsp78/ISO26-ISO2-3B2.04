# CU18 · Diagramas de análisis y diseño (uso de IA)

- **Herramienta:** Claude (asistente de IA con skill `diagramas-cu`), 15/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.
- **Caso de uso:** CU18 · Gestionar roles y permisos (`RF18`, It20, Bloque 4).

## Prompt

> `/diagramas-cu CU18`
>
> A partir de la especificación de requisitos de CU18 (`docs/casos-de-uso/CU18/CU18_Gestionar_roles_y_permisos.pdf`), del código existente en el repositorio (arquitectura cliente-servidor en `comun`, `servidor` y `cliente`, incluyendo `Rol`, `Sesion`, `ManejadorPeticiones` y la tabla `usuario` de CU23), de los diagramas previos del proyecto y de `DECISIONS.md`, genera en PlantUML los diagramas de análisis (diagrama de clases BCE con estereotipos frontera, control y entidad, y diagrama de secuencia de análisis) y los diagramas de diseño (diagrama de clases de diseño con interfaces y DTOs para `comun`, `servidor` y `cliente`, diagrama de secuencia de diseño y mockup de pantallas en Salt) para CU18 Gestionar roles y permisos, compilando los ficheros `.puml` y `.png` en `docs/diagramas/CU18/`.

## Qué hizo la IA

- Leyó la especificación de CU18, la arquitectura cliente-servidor del repositorio y los diagramas previos, y generó y compiló los 5 ficheros `.puml` junto con sus imágenes `.png` en `docs/diagramas/CU18/`:
  - `analisis_clases_CU18.puml` / `.png`
  - `analisis_secuencia_CU18.puml` / `.png`
  - `diseno_clases_CU18.puml` / `.png`
  - `diseno_secuencia_CU18.puml` / `.png`
  - `diseno_mockup_CU18.puml` / `.png`
- Revisó visualmente todas las imágenes compiladas y las compiló con `-DPLANTUML_LIMIT_SIZE=16384` para evitar recortes en los bordes.

## Qué he revisado yo

- Que las clases de análisis y sus estereotipos BCE cubren la gestión de cuentas de usuario, la matriz de permisos por rol y la comprobación RBAC en operaciones del servidor.
- Que los diagramas de secuencia de análisis y diseño reflejan los flujos principales, los flujos alternativos y de excepción (usuario duplicado, último administrador activo, permiso protegido `GESTIONAR_ROLES_PERMISOS`, acceso denegado) y las reglas de negocio del caso de uso.
- Que el diagrama de clases de diseño mantiene la separación en `comun`, `servidor` y `cliente` y encaja con el protocolo de texto del servidor y los componentes de CU23.
- Que el mockup Salt incluye la gestión de usuarios (listado filtrable, alta, modificación y cambio de estado) y la pestaña de permisos por rol.
