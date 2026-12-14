package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.util.function.UnaryOperator;

/**
 * Crea el servicio de estadísticas según la configuración (DEC-059). Usa las mismas propiedades
 * que {@link FabricaServicio}: {@code radiodiagnostico.modo}, {@code .host} y {@code .puerto}; y el
 * médico es el mismo que en CU06 ({@code radiodiagnostico.medico}).
 */
public final class FabricaServicioEstadisticas {

    private FabricaServicioEstadisticas() {
    }

    /**
     * @throws IllegalArgumentException si el modo o el puerto no son válidos
     */
    public static ServicioEstadisticas crear(UnaryOperator<String> propiedades) {
        String modo = valor(propiedades, FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_SOCKET);
        if (FabricaServicio.MODO_MEMORIA.equals(modo)) {
            return ServicioEstadisticasEnMemoria.conDatosDeEjemplo(idMedico(propiedades));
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
        return new ServicioEstadisticasSocket(host, puerto);
    }

    /**
     * Servicio de las estadísticas globales de CU21 (DEC-136), con la misma configuración.
     *
     * @throws IllegalArgumentException si el modo o el puerto no son válidos
     */
    public static ServicioEstadisticasGlobales crearGlobales(UnaryOperator<String> propiedades) {
        ServicioEstadisticas servicio = crear(propiedades);
        if (servicio instanceof ServicioEstadisticasSocket socket) {
            return new ServicioEstadisticasGlobalesSocket(socket.host(), socket.puerto());
        }
        return ServicioEstadisticasGlobalesEnMemoria.conDatosDeEjemplo();
    }

    /** Identificador del médico que usa este cliente (el mismo que en CU06 y CU08). */
    public static String idMedico(UnaryOperator<String> propiedades) {
        return FabricaServicioSolicitudes.idMedico(propiedades);
    }

    private static String valor(UnaryOperator<String> propiedades, String clave, String porDefecto) {
        String valor = propiedades.apply(clave);
        return valor == null || valor.isBlank() ? porDefecto : valor.strip();
    }
}
