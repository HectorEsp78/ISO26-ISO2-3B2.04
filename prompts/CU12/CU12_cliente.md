# CU12 · Implementación del cliente y del módulo comun (issue #28)

- **Herramienta:** Claude Code (asistente de IA), 25/11/2026.
- **Responsable:** Héctor Espinosa Navarro.
- **PR:** #50 (`feature/CU12-cliente`).

## Prompt

> vamos a empezar a desarrollar el primer CU que tengo asignado (CU12). vamos a empezar por la parte del cliente, ya que puede ser la más interactiva. dime qué tengo que hacer yo antes de empezar a desarrollar.

El asistente respondió con una lista de cosas pendientes antes de programar:

- Rama del cliente (estaba creada sobre un `develop` antiguo)
- Archivos sin seguimiento (`LabISO2.vpp.bak_*` y `docs/reuniones/`): «añádelos al .gitignore»
- Longitudes de nombre y apellidos y formato de la tarjeta sanitaria.
- Alcance de la búsqueda: «de momento solo DNI»
- Protocolo (nombres de las operaciones, códigos de error, escape del `;`, módulo `comun`).
- Clase `Paciente` y protocolo compartidos: «implementa la segunda opción» (módulo `comun`)
- JavaFX en el pom del cliente.
- JaCoCo por ramas al 75 %.
- Pantallas JavaFX fuera de la cobertura.

> quiero que hagas todo lo que te pido utilizando las ramas correctas (quiero que me lo preguntes a mi antes de crear una rama, para que yo compruebe si existe una rama que ya pueda ser utilizada). 

Ramas que elegí cuando el asistente preguntó: la especificación, `DECISIONS.md` y el `.gitignore` en `feature/CU12-documentacion`, y el cliente, el módulo `comun` y los pom en `feature/CU12-cliente`.

Petición posterior en la misma sesión:

> quiero que añadas una opción para comprobar si un paciente existe y esta activo, si no existe. 

## Qué se generó

- **Módulo `comun`** (DEC-058): `Paciente`, `EstadoPaciente`, `CampoPaciente`, `ErrorValidacion`, `ValidadorPaciente` (reglas de la DEC-055), `Protocolo`, `Respuesta` y `CodigoError` (DEC-057 y DEC-061).
- **Cliente** (`servicio`, `logica` y `presentacion`): `ServicioPacientes` con `ServicioPacientesSocket` y `ServicioPacientesEnMemoria`, `FabricaServicio`, `GestorPacientesCliente`, `MensajesError`, `Formatos`, `Resultado`, `PantallaBusquedaPacientes` y `FormularioPaciente` (JavaFX + FXML + CSS).
- La operación `COMPROBAR_PACIENTE` para CU13 (DEC-061).
- Los pom: JavaFX 21 y `javafx-maven-plugin` (DEC-059), y JaCoCo por ramas al 75 % sin contar `presentacion` (DEC-060).
- La especificación de CU12 actualizada y las decisiones nuevas en `DECISIONS.md`.

## Qué he revisado yo

- Que el código no tiene dependencias sobrantes ni decisiones de arquitectura que no hubiéramos acordado.
- Que los métodos hacen lo que dicen.
- Que las pantallas se abren y funcionan en modo `memoria` y contra el servidor.
