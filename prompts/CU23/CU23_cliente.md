# CU23 · Cliente (uso de IA)

- **Herramienta:** Claude (asistente de IA), 14/12/2026.
- **Responsable que revisa:** Carla Dacuña Fernández.

## Prompt

> Implementa la lógica del cliente de CU23 en feature/CU23-cliente (servicio de red + lógica, sin lógica en presentacion) y las pantallas JavaFX, reutilizando lo que ya hay en el cliente. Misma entrega: parche, pasos, tests y comandos.

Contexto que se le dio al asistente:

- El diseño de CU23 (`docs/diseno/CU23/CU23_Diseno.md`) y las decisiones DEC-160 a DEC-163.
- El servidor de CU23 ya integrado en `develop` (PR #262) y el patrón de los demás casos de uso del cliente (servicio por sockets, servicio en memoria, fábrica, clase de control y pantalla sin lógica).
- Reglas de la profesora: reutilizar el código existente y no programar de más.

## Qué generó la IA

- `servicio`: `SesionCliente` (sesión del cliente y sobre `SESION;token;…`), `ServicioAcceso`, `ServicioAccesoSocket` (reutiliza la conexión de `ServicioEstadisticasSocket`), `ServicioAccesoEnMemoria`, `FabricaServicioAcceso` y `ExcepcionServicioAcceso`.
- `logica`: `GestorAccesoCliente`, `ResultadoAcceso` y `MensajesAcceso`.
- `presentacion`: `PantallaAcceso` (+ `PantallaAcceso.fxml`), `TareaAcceso` y los cambios de `AplicacionCliente` (arranca en el acceso, barra con usuario y «Cerrar sesión»).
- Un cambio de una línea (`salida.println(SesionCliente.envolver(peticion))`) en los 16 `Servicio*Socket` existentes.
- En el servidor, `Principal` pasa `exigirSesion = true` a `Servidor.crear`.
- 44 tests nuevos del cliente.

## Qué he revisado yo

- [ ] Que `mvn clean verify` pasa en local (BUILD SUCCESS en los tres módulos) y la cobertura de ramas del módulo `cliente`.
- [ ] Que la pantalla de acceso no tiene lógica (solo llama a `GestorAccesoCliente`) y que la contraseña no se guarda ni se escribe en ningún mensaje.
- [ ] Que con el servidor real entro con `admin1`, `recepcion1` y `medico1` (contraseña `Radio2026!`), que `baja1` da «cuenta desactivada» y que 5 fallos seguidos bloquean la cuenta.
- [ ] Que «Cerrar sesión» vuelve a la pantalla de acceso y que sin sesión el servidor rechaza las demás operaciones con `SESION_NO_VALIDA`.
- [ ] Que con `-Dradiodiagnostico.modo=memoria` el cliente funciona sin servidor.
