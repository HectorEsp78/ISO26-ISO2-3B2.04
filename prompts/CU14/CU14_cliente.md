# CU14 · Cliente · Prompt e implementación

## Objetivo
Implementar la parte de cliente de CU14 «Administrar agendas»: servicios socket y en memoria,
fábrica, gestor de lógica, mensajes y formatos, y la pantalla de administración de agendas y de
consulta de disponibilidad.

## Prompt de partida (resumen)
> Implementa el cliente de CU14 como el de los demás CU: servicio de agendas con fábrica y modo
> socket/en memoria, gestor de lógica con mensajes y formatos, pantallas de agendas y de
> disponibilidad del médico, integración como pestañas según el rol y pruebas JUnit. Respeta
> DEC-108 (consulta de disponibilidad de solo lectura) y no accedas directamente a la base de datos.

## Implementación realizada
- `cliente/servicio`: servicio de agendas socket y en memoria, su fábrica y la excepción del
  servicio.
- `cliente/logica`: `GestorAgendasCliente`, resultados, mensajes y formatos de agendas.
- `cliente/presentacion`: pantallas de agendas y de disponibilidad con sus tareas en segundo plano.
- Pruebas: `ServicioAgendasEnMemoriaTest`, `ServicioAgendasSocketTest`, `FabricaServicioAgendasTest`,
  `MensajesYFormatosAgendasTest`, `GestorAgendasClienteTest` y `GestorAgendasClientePruebasCU14Test`.

## Verificación
`mvn verify` con el umbral de ramas del proyecto (≥ 75 %, DEC-033 / DEC-060).
