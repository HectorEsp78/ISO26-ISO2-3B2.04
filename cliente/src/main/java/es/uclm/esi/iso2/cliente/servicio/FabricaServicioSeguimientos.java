package es.uclm.esi.iso2.cliente.servicio;

import java.util.Properties;
import java.util.function.UnaryOperator;

/**
 * Crea el servicio de seguimientos con la misma configuración que {@link FabricaServicio}.
 */
public final class FabricaServicioSeguimientos {

    private FabricaServicioSeguimientos() {
    }

    public static IServicioSeguimientos crear(UnaryOperator<String> propiedades) {
        ServicioPacientes pacientes = FabricaServicio.crear(propiedades);
        if (pacientes instanceof ServicioPacientesSocket socket) {
            return new ServicioSeguimientosSocket(socket.host(), socket.puerto());
        }
        return ServicioSeguimientosEnMemoria.conDatosDeEjemplo();
    }

    public static IServicioSeguimientos crear(Properties propiedades) {
        return crear(propiedades::getProperty);
    }
}
