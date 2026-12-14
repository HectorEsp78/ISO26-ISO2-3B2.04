# CU24 · Implementación de comun y servidor (uso de IA)

- **Herramienta:** Claude (asistente de IA), 15/12/2026.
- **Responsable que revisa:** Héctor Espinosa Navarro.

## Prompt

> ya están subidas, empieza con la implementación del servidor. de nuevo sigue el mismo procedimiento de siempre. crea
> la rama servidor, implementa todo lo necesario de los módulos servidor y comun (si es necesario) y además quiero que
> actualices la wiki con la nueva especificación y los diagramas, como en los anteriores cdu

Contexto: implementar el servidor de CU24 «Crear copia de seguridad» según `docs/diseno/CU24/CU24_Diseno.md` y
DEC-164 a DEC-168: volcado de la base de datos con `mysqldump` detrás de una interfaz, copias en una carpeta del
servidor, una copia a la vez y solo para el administrador (sobre de sesión de CU23).

## Qué se generó

- `comun`: `CopiaSeguridad`, `MotivoFalloCopia`, `ProtocoloCopiasSeguridad` y dos códigos nuevos en `CodigoError`
  (bloque CU24: `COPIA_EN_CURSO` y `COPIA_FALLIDA`).
- `servidor`: paquete `copiasseguridad` (`ICopiaSeguridadService`, `CopiaSeguridadService`, `CopiaSeguridadException`,
  `AlmacenCopias`, `IVolcadorBaseDatos`, `VolcadorMysqldump`, `DatosConexionMysql`, `IEjecutorProcesos`,
  `EjecutorProcesos`, `ResultadoProceso`), `red/OperacionesCopiasSeguridad`, una sobrecarga de `Servidor.crear` con el
  volcador y la carpeta, dos claves nuevas en `Configuracion` y `servidor.properties`, y el montaje en `Principal`.
- Pruebas (CP-CU24-01 a 38 y 49 a 58): `CopiaSeguridadTest`, `ProtocoloCopiasSeguridadTest`, `AlmacenCopiasTest`,
  `DatosConexionMysqlTest`, `EjecutorProcesosTest`, `VolcadorMysqldumpTest`, `CopiaSeguridadServiceTest`,
  `OperacionesCopiasSeguridadTest` y `ServidorCopiasSeguridadTest` (sockets y H2, con un volcador falso).
- Cambios de documentación: README (claves nuevas), `.gitignore` (`copias/`), DEC-166 y el diseño (ver abajo).

## Qué he revisado yo

- Que la contraseña de MySQL no va nunca en la orden de `mysqldump` (va en un fichero temporal `rw-------` que se borra
  siempre) ni en los mensajes de error.
- Que una copia fallida no deja ningún fichero y que una copia nueva nunca sustituye a otra: durante la revisión se vio
  que `Files.move` con `ATOMIC_MOVE` sustituye el destino en Linux, así que se publica con `Files.move` sin opciones y se
  corrigieron DEC-166 y el diseño. También se pasó el cerrojo de `ReentrantLock` a `AtomicBoolean` y la copia publicada
  queda con permisos `rw-------`.
- Prueba real con MySQL 8.4 y `mysqldump` en local: dos copias en el mismo segundo (`_2`), la lista ordenada,
  contraseña errónea → `VOLCADO_FALLIDO` sin fichero, herramienta inexistente → `HERRAMIENTA_NO_DISPONIBLE`.
- `mvn verify` en verde en local (cobertura de ramas de `comun` 93,7 % y de `servidor` 91,3 %).
