# CU24 · Implementación del cliente (uso de IA)

- **Herramienta:** Claude (asistente de IA), 15/12/2026.
- **Responsable que revisa:** Héctor Espinosa Navarro.

## Prompt

> perfecto, ahora pasamos a la implementación del cliente

Contexto: implementar el cliente de CU24 «Crear copia de seguridad» según `docs/diseno/CU24/CU24_Diseno.md` y DEC-167 y
DEC-168, siguiendo el estilo del cliente de CU20 (servicio por sockets y en memoria, gestor con resultado y mensajes, y
pantalla FXML que solo muestra lo que devuelve el gestor), con la pestaña nueva en la ventana del administrador.

## Qué se generó

- `servicio`: `ServicioCopiasSeguridad`, `ServicioCopiasSeguridadSocket` (sobre de sesión de CU23; 5 s para listar y
  11 min para crear), `ServicioCopiasSeguridadEnMemoria`, `FabricaServicioCopiasSeguridad` y
  `ExcepcionServicioCopiasSeguridad` (código y motivo del fallo).
- `logica`: `GestorCopiasSeguridadCliente`, `ResultadoCopiasSeguridad`, `MensajesCopiasSeguridad` y
  `FormatosCopiasSeguridad` (tamaño en B, KB, MB, GB o TB con coma decimal y fecha `dd/MM/yyyy HH:mm:ss`).
- `presentacion`: `PantallaCopiasSeguridad` y su FXML, `TareaCopiasSeguridad`, y la pestaña «Copias de seguridad (CU24)»
  y la pantalla `copiasseguridad` en `AplicacionCliente`.
- Pruebas (CP-CU24-39 a 48 y 59 a 64): `ServicioCopiasSeguridadSocketTest`, `ServicioCopiasSeguridadEnMemoriaTest`,
  `FabricaServicioCopiasSeguridadTest`, `GestorCopiasSeguridadClienteTest` y `FormatosCopiasSeguridadTest`.
- README y comentario de `radiodiagnostico.pantalla` en `cliente/pom.xml`; casos nuevos en el diseño.

## Qué he revisado yo

- Que crear una copia espera la respuesta 11 minutos (más que el límite de 10 del servidor) y que la ventana no se
  congela mientras tanto: los botones se desactivan y se avisa de que puede tardar.
- Los mensajes, uno por motivo de fallo, y que una sesión caducada usa el mensaje de CU23 en lugar de «error inesperado»
  (se vio en la prueba de punta a punta y se corrigió).
- Prueba de punta a punta con la pantalla real contra un servidor por sockets (H2 para la sesión de `admin1` y
  `mysqldump` real contra MySQL 8.4): lista vacía, dos copias en el mismo segundo (`_2`), servidor sin `mysqldump`,
  sesión no válida y servidor apagado, con capturas de la pantalla.
- `mvn verify` en verde en local (cobertura de ramas del cliente 95,7 %).
