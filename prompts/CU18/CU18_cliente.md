# CU18 · Implementación del cliente (uso de IA)

- **Herramienta:** Claude (asistente de IA), 15/12/2026.
- **Responsable:** Óscar Carrasco Ramírez.
- **Caso de uso:** CU18 · Gestionar roles y permisos (`RF18`, It20, Bloque 4, rama `feature/CU18-cliente`).

## Prompt

> Ahora desarrolla la parte del cliente

Contexto y decisiones aplicadas:

- Rama basada en `feature/CU18-servidor` (`ff662b9`) para reutilizar los DTOs (`UsuarioSistema`, `PermisoSistema`, `AltaUsuarioRequestDTO`, `ModificarUsuarioRequestDTO`, `FiltroUsuariosDTO`, `PermisosRolDTO`, `ActualizarPermisosRolRequestDTO`), `ValidadorRolesPermisos`, `ProtocoloRolesPermisos` y códigos `CodigoError` de `comun`, además de `Rol` y `SesionCliente` de CU23.
- Seguir la arquitectura cliente del repositorio (misma estructura que CU24 y CU07):
  - `cliente.servicio`: `IServicioRolesPermisos`, `ExcepcionServicioRolesPermisos`, `ServicioRolesPermisosSocket` (envolviendo cada petición con `SesionCliente.envolver`), `ServicioRolesPermisosEnMemoria` y `FabricaServicioRolesPermisos`.
  - `cliente.logica`: `ResultadoRolesPermisos`, `MensajesRolesPermisos` (delegando sesión/errores comunes en `MensajesAcceso`) y `GestorRolesPermisosCliente` (prevalidación con `ValidadorRolesPermisos`).
  - `cliente.presentacion`: `PantallaRolesPermisos` + `PantallaRolesPermisos.fxml` (pestañas *Usuarios y roles* y *Matriz de permisos por rol*, visualización de permisos efectivos y protección visual de `GESTIONAR_ROLES_PERMISOS` en `ADMINISTRADOR`), `FormularioUsuarioRol`, `TareaRolesPermisos` e integración en `AplicacionCliente` (pestaña `Roles y permisos (CU18)` en el menú del administrador y propiedad `-Dradiodiagnostico.pantalla=rolespermisos`).
- Sin añadir pruebas unitarias nuevas en esta rama (pruebas cruzadas según DEC-096).

## Qué se generó

- **Capa de servicio (`cliente.servicio`):** `IServicioRolesPermisos`, `ExcepcionServicioRolesPermisos`, `ServicioRolesPermisosSocket`, `ServicioRolesPermisosEnMemoria` y `FabricaServicioRolesPermisos`.
- **Capa de lógica (`cliente.logica`):** `ResultadoRolesPermisos`, `MensajesRolesPermisos` y `GestorRolesPermisosCliente`.
- **Capa de presentación (`cliente.presentacion`):** `PantallaRolesPermisos`, `PantallaRolesPermisos.fxml`, `FormularioUsuarioRol`, `TareaRolesPermisos`, registro en `AplicacionCliente` y documentación en `cliente/pom.xml`.

## Qué he revisado yo

- Que `ServicioRolesPermisosSocket` envuelve todas las peticiones con `SesionCliente.envolver(peticion)` para funcionar con el servidor real de CU23 + CU18.
- Que `PantallaRolesPermisos` cubre todos los flujos del diseño (consulta filtrable, permisos efectivos del usuario seleccionado, alta, modificación de rol, activación/desactivación con protección RN-06 y matriz de permisos por rol con protección RN-08) ejecutando las llamadas en segundo plano (`TareaRolesPermisos`).
- Que `mvn -B verify` compila y pasa las suites de tests y los umbrales de cobertura JaCoCo (≥ 75 %) en `comun`, `servidor` y `cliente`.
