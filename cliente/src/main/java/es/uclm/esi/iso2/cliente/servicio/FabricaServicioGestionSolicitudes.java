package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.util.function.UnaryOperator;

/**
 * Crea el servicio de CU08 según la configuración (DEC-059). Usa las mismas propiedades que
 * {@link FabricaServicioSolicitudes}: {@code radiodiagnostico.modo}, {@code .host}, {@code .puerto}
 * y {@code radiodiagnostico.medico}, con el que el médico se identifica hasta que exista CU23
 * (DEC-072).
 */
public final class FabricaServicioGestionSolicitudes {

    private FabricaServicioGestionSolicitudes() {
    }

    /**
     * @throws IllegalArgumentException si el modo o el puerto no son válidos
     */
    public static ServicioGestionSolicitudes crear(UnaryOperator<String> propiedades) {
        String modo = valor(propiedades, FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_SOCKET);
        if (FabricaServicio.MODO_MEMORIA.equals(modo)) {
            return ServicioGestionSolicitudesEnMemoria.conDatosDeEjemplo(idMedico(propiedades));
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
        return new ServicioGestionSolicitudesSocket(host, puerto);
    }

    /** Identificador del médico que usa este cliente (el mismo que en CU06). */
    public static String idMedico(UnaryOperator<String> propiedades) {
        return FabricaServicioSolicitudes.idMedico(propiedades);
    }

    private static String valor(UnaryOperator<String> propiedades, String clave, String porDefecto) {
        String valor = propiedades.apply(clave);
        return valor == null || valor.isBlank() ? porDefecto : valor.strip();
    }
}
