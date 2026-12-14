package es.uclm.esi.iso2.cliente.servicio;

import java.util.function.UnaryOperator;

/**
 * Crea el servicio de acceso según la configuración (DEC-059). Usa las mismas propiedades que
 * {@link FabricaServicio}: {@code radiodiagnostico.modo}, {@code .host} y {@code .puerto}.
 */
public final class FabricaServicioAcceso {

    private FabricaServicioAcceso() {
    }

    /**
     * @throws IllegalArgumentException si el modo o el puerto no son válidos
     */
    public static ServicioAcceso crear(UnaryOperator<String> propiedades) {
        ServicioEstadisticas servicio = FabricaServicioEstadisticas.crear(propiedades);
        if (servicio instanceof ServicioEstadisticasSocket socket) {
            return new ServicioAccesoSocket(socket.host(), socket.puerto());
        }
        return ServicioAccesoEnMemoria.conDatosDeEjemplo();
    }
}
