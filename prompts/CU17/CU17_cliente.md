# CU17 · Implementación del cliente

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> Ahora quiero hacer el caso de uso con sus requisitos, analisis, diseño e implementacion como los otros para el CU17, coge toda la informacion que necesites o preguntamela a mi, ya he creado los issues, solo tienes que darme la descripcion de cada uno y es el #236, #237 y 238 respectivamente

Contexto que se le dio al asistente:

- Implementar el cliente de CU17 con la estructura en capas de CU04 y CU21 (DEC-059, DEC-136 y DEC-152): pantalla JavaFX sin lógica, clase de control y servicio con implementaciones por sockets y en memoria.
- Reutilizar el protocolo y los validadores de `comun`, de modo que el cliente compruebe los datos con las mismas reglas que el servidor.
- Java 21, Maven, JavaFX, JUnit, cobertura de ramas mínima del 75 % (el paquete `presentacion` queda excluido).

## Qué se generó

`ServicioConfiguracion` con `ServicioConfiguracionSocket` y `ServicioConfiguracionEnMemoria`, `FabricaServicioConfiguracion`, `ExcepcionServicioConfiguracion`, `GestorConfiguracionCliente`, `ResultadoConfiguracion`, `MensajesConfiguracion`, `FormatosConfiguracion`, `TareaConfiguracion`, la pantalla `PantallaConfiguracion` con su FXML (pestañas «Tipos de prueba» y «Horario del centro») y la pestaña «Configuración (CU17)» en la ventana del administrador de `AplicacionCliente`; pruebas JUnit de la lógica y los servicios.

## Qué he revisado yo

`mvn clean verify` en verde y la pantalla abierta en modo sin servidor (`-Dradiodiagnostico.modo=memoria -Dradiodiagnostico.rol=administrador -Dradiodiagnostico.pantalla=configuracion`): crear, modificar, desactivar y activar un tipo, ver que un nombre repetido se rechaza, y guardar el horario de un día con dos tramos, con tramos solapados y vacío.
