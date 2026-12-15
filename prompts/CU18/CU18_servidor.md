# CU18 · Implementación del servidor (uso de IA)

- **Herramienta:** Claude (asistente de IA), 15/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.
- **Caso de uso:** CU18 · Gestionar roles y permisos (`RF18`, It20, Bloque 4, rama `feature/CU18-servidor`).

## Prompt

> Desarrolla la parte del servidor del cu18, la desarrolladora del cu23, que ya esta hecho, me ha dicho esto: Su CU18 (#239 y #240) también va a crear Rol, la tabla usuario y una comprobación de permisos en ManejadorPeticiones. Pregúntale quién define Rol y usuario. Si lo hace él primero, mi parche del servidor se reduce. Ya lo ha hecho ella asi que revisalo y tenlo en cuenta

Aclaraciones y contexto aplicados:

- Reutilizar íntegramente `es.uclm.esi.iso2.comun.dominio.Rol`, `Sesion`, la tabla `usuario (id, rol, activo)` de `01_esquema.sql` y la infraestructura `exigirSesion` / `VerificacionSesion` de `ManejadorPeticiones` ya implementadas en **CU23** (DEC-160 a DEC-162), evitando cualquier duplicidad.
- Añadir en `comun` el contrato compartido de CU18 (`UsuarioSistema`, `PermisoSistema`, `AltaUsuarioRequestDTO`, `ModificarUsuarioRequestDTO`, `FiltroUsuariosDTO`, `PermisosRolDTO`, `ActualizarPermisosRolRequestDTO`, `ValidadorRolesPermisos`, `ProtocoloRolesPermisos` y códigos `// --- CU18 ---` en `CodigoError`).
- Añadir únicamente las tablas `permiso` y `rol_permiso` en `01_esquema.sql` y el catálogo inicial de permisos + matriz por rol en `02_datos.sql` (compatible con MySQL y H2, DEC-093).
- Implementar el paquete `es.uclm.esi.iso2.servidor.roles` (`IRolesPermisosService`, `RolesPermisosService`, `IRolesPermisosDAO`, `RolesPermisosDAO`, `RolesPermisosException`, `VerificacionPermiso`, `MapaPermisosOperaciones`) y `OperacionesRolesPermisos` en `servidor.red`.
- Integrar `exigirPermisos(VerificacionPermiso)` en `ManejadorPeticiones` junto a `exigirSesion` de CU23 en `Servidor.crear(...)`, sin crear pruebas unitarias nuevas en esta rama (pruebas cruzadas según DEC-096).

## Qué se generó

- **Módulo `comun`**: bloque `// --- CU18 ---` en `CodigoError`, DTOs reutilizando `Rol`, `ValidadorRolesPermisos` (alineado con `usuario.id VARCHAR(20)`) y `ProtocoloRolesPermisos`.
- **SQL (`01_esquema.sql` y `02_datos.sql`)**: tablas `permiso` y `rol_permiso` más catálogo inicial de 23 permisos y matriz por defecto para `PACIENTE`, `MEDICO`, `ADMINISTRATIVO` y `ADMINISTRADOR`.
- **Paquete `servidor.roles` y `servidor.red`**: lógica RBAC con protección de último administrador activo (`RN-06`), permiso protegido `GESTIONAR_ROLES_PERMISOS` (`RN-08`), actualización atómica de permisos por rol (`RN-07`), mapeo centralizado de operaciones (`MapaPermisosOperaciones`), `OperacionesRolesPermisos`, hook `exigirPermisos` en `ManejadorPeticiones` e integración en `Servidor.java`.

## Qué he revisado yo

- Que no se duplica `Rol` ni la tabla `usuario` de CU23 y que `CredencialDAO` y los tests de CU23 siguen funcionando sin cambios.
- Que `mvn -B clean verify` compila y pasa toda la suite de tests (incluido `ScriptSqlTest` y tests de `ManejadorPeticiones`/CU23) y la comprobación de cobertura JaCoCo (≥ 75 %) en `comun`, `servidor` y `cliente`.
