# CU09 · Implementación del cliente (issue #42)

- **Herramienta:** Claude (asistente de IA), 26/11/2026 (servicios y lógica) y 06/12/2026 (pantallas).
- **Responsable:** Carla Dacuña Fernández.

## Prompt

> Vamos a hacer la implementación del cliente. (Después, el 06/12:) Dame las pantallas del JavaFX.

Contexto que se le dio al asistente:

- Estructura del cliente de CU12 y CU13 (DEC-059 y DEC-060): pantallas sin lógica, clase de control que se pueda probar con JUnit, servicio por sockets y servicio en memoria.
- DEC-068 a DEC-073, el servidor de CU09 ya en `develop` y los mockups de `docs/diagramas/CU09/`.
- Java 21, Maven, JavaFX 21, JUnit y cobertura de ramas mínima del 75 % (la capa `presentacion` queda fuera, DEC-060).

## Qué hizo la IA

- Servicios y lógica (PR #68): modelo y protocolo de informes en `comun`; `ServicioInformes`, `ServicioInformesSocket`, `ServicioInformesEnMemoria` y `FabricaServicioInformes`; `GestorInformesCliente`, `MensajesErrorInformes` y `ResultadoInformes`; 91 tests.
- Pantallas: `PantallaBusquedaInformes`, `FormularioInforme` y `VisorImagenes` con sus `.fxml`, `TareaInformes` y la opción `-Dradiodiagnostico.pantalla=informes` en `AplicacionCliente`.
- Pequeña lógica nueva en `logica` para que las pantallas no tengan ninguna: `FormatosInformes` y `GestorInformesCliente.guardarYFinalizar` (guarda lo escrito antes de finalizar), con sus tests.

## Qué he revisado yo

- Que las pantallas no tienen lógica: solo llaman a `GestorInformesCliente` y muestran su resultado.
- `mvn verify` en local con `BUILD SUCCESS`.
- Que he abierto las pantallas con `mvn javafx:run "-Dradiodiagnostico.modo=memoria" "-Dradiodiagnostico.pantalla=informes"`: buscar, crear, guardar, finalizar y ver imágenes.

## Revisión por otra persona y CI

 PR #68 (servicios y lógica), revisada por Óscar, y PR #92 (pantallas), revisada por Alberto; check `build` en verde.
