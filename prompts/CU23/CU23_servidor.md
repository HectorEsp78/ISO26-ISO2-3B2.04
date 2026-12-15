# CU23 · Servidor (uso de IA)

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable que revisa:** Carla Dacuña Fernández.

## Prompt

> Implementa el servidor de CU23 en feature/CU23-servidor desde develop según las DEC aprobadas. Reutiliza lo existente (ManejadorPeticiones, ScriptSql, FabricaConexiones, helpers de Operaciones…) y extrae lo duplicado a una clase común solo si no toca código de otro compañero sin avisar. Dame un parche aplicable con git apply, la sección SQL, y los pasos exactos: rama, aplicar, mvn verify, commits con (#n), push y PR con Closes #[sub-issue] y Refs #[issue padre].

Contexto que se le dio al asistente:

- El diseño de CU23 (`docs/diseno/CU23/CU23_Diseno.md`) y las propuestas DEC-160 a DEC-163.
- Los patrones de CU12 (`OperacionesPacientes`), CU13 (`Clock` y comprobación por interfaz funcional) y CU17 (`OperacionesConfiguracion`, excepción con código y detalle).
- Reglas de la profesora: reutilizar el código existente y no programar de más.

## Qué generó la IA

- `comun`: `Rol`, `DatosAcceso`, `Sesion`, `ValidadorAcceso`, `ProtocoloAcceso` y el bloque `// --- CU23 ---` de `CodigoError`.
- `servidor`: paquete `autenticacion` (`IAutenticacionService`, `AutenticacionService`, `ISesionService`, `VerificacionSesion`, `SesionService`, `HasheadorContrasenas`, `AutenticacionException`, `ICredencialDAO`, `CredencialDAO`, `CuentaAcceso`) y `OperacionesAcceso`.
- Un único cambio en código de otros: `ManejadorPeticiones.exigirSesion(...)` (opt-in, sin efecto si no se llama) y su registro en `Servidor.crear` (sobrecarga con `exigirSesion`, `false` por defecto).
- SQL: tablas `usuario` (mínima, CU18 la ampliará) y `credencial` en `01_esquema.sql`, y cuatro usuarios de ejemplo en `02_datos.sql`.
- 52 tests: 43 sin base de datos y 9 con H2.

## Qué he revisado yo

- [ ] Que `mvn clean verify` pasa en local (BUILD SUCCESS en los tres módulos) y la cobertura de ramas del módulo.
- [ ] Que no se ha tocado nada de otros casos de uso salvo `ManejadorPeticiones` y `Servidor`.
- [ ] Que el hash y la sal nunca salen del servidor ni aparecen en `toString` ni en el registro.
- [ ] Que el servidor sigue funcionando sin sesión (no se activa `exigirSesion` hasta la PR del cliente).
