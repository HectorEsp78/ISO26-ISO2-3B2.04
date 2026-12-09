package es.uclm.esi.iso2.cliente.servicio;

import java.util.Properties;
import java.util.function.UnaryOperator;

/**
 * Crea el servicio de listas de espera con la misma configuración que el de pacientes
 * ({@link FabricaServicio}): {@code radiodiagnostico.modo}, {@code radiodiagnostico.host} y
 * {@code radiodiagnostico.puerto}.
 */
public final class FabricaServicioListasEspera {

    private FabricaServicioListasEspera() {
    }

    /**
     * @throws IllegalArgumentException si el modo o el puerto no son válidos
     */
    public static IServicioListasEspera crear(UnaryOperator<String> propiedades) {
        ServicioPacientes pacientes = FabricaServicio.crear(propiedades);
        if (pacientes instanceof ServicioPacientesSocket socket) {
            return new ServicioListasEsperaSocket(socket.host(), socket.puerto());
        }
        return ServicioListasEsperaEnMemoria.conDatosDeEjemplo();
    }

    /** Sobrecarga con {@link Properties} según el diagrama de diseño de CU15. */
    public static IServicioListasEspera crear(Properties propiedades) {
        return crear(propiedades::getProperty);
    }
}
