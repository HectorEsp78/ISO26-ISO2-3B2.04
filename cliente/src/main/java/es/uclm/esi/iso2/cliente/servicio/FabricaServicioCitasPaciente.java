package es.uclm.esi.iso2.cliente.servicio;

import java.util.Properties;
import java.util.function.UnaryOperator;

/**
 * Crea el servicio de citas del paciente (CU01) con la misma configuración que {@link FabricaServicio}:
 * {@code radiodiagnostico.modo}, {@code radiodiagnostico.host} y {@code radiodiagnostico.puerto},
 * además de {@code radiodiagnostico.paciente} para el DNI provisional hasta CU23 (DEC-099).
 */
public final class FabricaServicioCitasPaciente {

    public static final String PROPIEDAD_PACIENTE = "radiodiagnostico.paciente";

    private FabricaServicioCitasPaciente() {
    }

    /**
     * Crea el servicio a partir de un objeto {@link Properties}.
     *
     * @throws IllegalArgumentException si el modo o el puerto no son válidos
     */
    public static IServicioCitasPaciente crear(Properties propiedades) {
        return crear(clave -> propiedades == null ? null : propiedades.getProperty(clave));
    }

    /**
     * Crea el servicio leyendo las propiedades con la función indicada (por ejemplo {@code System::getProperty}).
     *
     * @throws IllegalArgumentException si el modo o el puerto no son válidos
     */
    public static IServicioCitasPaciente crear(UnaryOperator<String> propiedades) {
        ServicioPacientes pacientes = FabricaServicio.crear(propiedades);
        if (pacientes instanceof ServicioPacientesSocket socket) {
            return new ServicioCitasPacienteSocket(socket.host(), socket.puerto());
        }
        return ServicioCitasPacienteEnMemoria.conDatosDeEjemplo();
    }

    /** DNI/NIE del paciente indicado al arrancar, o cadena vacía para que lo escriba en pantalla (DEC-099). */
    public static String dniPaciente(UnaryOperator<String> propiedades) {
        String valor = propiedades.apply(PROPIEDAD_PACIENTE);
        return valor == null || valor.isBlank() ? "" : valor.strip();
    }
}
