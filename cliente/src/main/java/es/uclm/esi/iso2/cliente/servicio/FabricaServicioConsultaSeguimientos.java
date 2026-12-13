package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.util.function.UnaryOperator;

/**
 * Crea el servicio de consulta de seguimientos según la configuración (DEC-059). Usa las mismas
 * propiedades que {@link FabricaServicio}: {@code radiodiagnostico.modo}, {@code .host} y
 * {@code .puerto}, más {@code radiodiagnostico.paciente} (DNI/NIE del paciente que usa el cliente)
 * mientras no exista el inicio de sesión de CU23 (DEC-099).
 */
public final class FabricaServicioConsultaSeguimientos {

    public static final String PROPIEDAD_PACIENTE = "radiodiagnostico.paciente";

    private FabricaServicioConsultaSeguimientos() {
    }

    /**
     * @throws IllegalArgumentException si el modo o el puerto no son válidos
     */
    public static IServicioConsultaSeguimientos crear(UnaryOperator<String> propiedades) {
        String modo = valor(propiedades, FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_SOCKET);
        if (FabricaServicio.MODO_MEMORIA.equals(modo)) {
            return ServicioConsultaSeguimientosEnMemoria.conDatosDeEjemplo();
        }
        if (!FabricaServicio.MODO_SOCKET.equals(modo)) {
            throw new IllegalArgumentException("Modo desconocido: " + modo);
        }
        String host = valor(propiedades, FabricaServicio.PROPIEDAD_HOST, "localhost");
        String textoPuerto = valor(propiedades, FabricaServicio.PROPIEDAD_PUERTO,
                String.valueOf(Protocolo.PUERTO_POR_DEFECTO));
        int puerto;
        try {
            puerto = Integer.parseInt(textoPuerto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Puerto no válido: " + textoPuerto, e);
        }
        if (puerto < 1 || puerto > 65535) {
            throw new IllegalArgumentException("Puerto no válido: " + textoPuerto);
        }
        return new ServicioConsultaSeguimientosSocket(host, puerto);
    }

    /** DNI/NIE del paciente indicado al arrancar, o cadena vacía para que lo escriba en la pantalla. */
    public static String dniPaciente(UnaryOperator<String> propiedades) {
        return valor(propiedades, PROPIEDAD_PACIENTE, "");
    }

    private static String valor(UnaryOperator<String> propiedades, String clave, String porDefecto) {
        String valor = propiedades.apply(clave);
        return valor == null || valor.isBlank() ? porDefecto : valor.strip();
    }
}
