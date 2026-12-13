# CU04 · Implementación del cliente

- **Herramienta:** Claude (asistente de IA), 13/12/2026.
- **Responsable:** Alberto Calvo De Mora Riballo.

## Prompt

> quiero que hagas lo mismo de requisitos, analisis diseño e implemnetacion, no las pruebas cruzadas del CU04, sino que es el que me toca a mi hacer todo menos las pruebas cruzadas

Contexto que se le dio al asistente:

- Implementar el cliente de CU04 con la estructura en capas de CU03 (DEC-059, DEC-101 y DEC-142): pantalla JavaFX sin lógica, clase de control y servicio con implementaciones por sockets y en memoria.
- Reutilizar el protocolo y el validador de `comun`, de modo que el cliente compruebe los datos con las mismas reglas que el servidor.
- Evitar el fallo de la barra de estado de CU22 (#167): tras enviar, el mensaje de confirmación no debe quedar tapado por «Conectando con el servidor…».
- Java 21, Maven, JavaFX, JUnit, cobertura de ramas mínima del 75 % (el paquete `presentacion` queda excluido).

## Qué se generó

`ServicioOpinion` con `ServicioOpinionSocket` y `ServicioOpinionEnMemoria`, `FabricaServicioOpinion`, `ExcepcionServicioOpinion`, `GestorOpinionCliente`, `ResultadoOpinion`, `MensajesOpinion`, `FormatosOpinion`, `TareaOpinion`, la pantalla `PantallaOpinion` con su FXML y la pestaña «Incidencias y encuestas (CU04)» en la ventana del paciente de `AplicacionCliente`; pruebas JUnit de la lógica y los servicios.

## Qué he revisado yo

`mvn clean verify` en verde y la pantalla abierta en modo sin servidor (`-Dradiodiagnostico.modo=memoria -Dradiodiagnostico.rol=paciente -Dradiodiagnostico.pantalla=incidencias`): ver pruebas, enviar una incidencia con y sin prueba, enviar una encuesta y comprobar que la segunda de la misma prueba no se deja.
