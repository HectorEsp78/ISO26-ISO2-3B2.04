package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.util.function.UnaryOperator;

/**
 * Crea el servicio de copias de seguridad (CU24) según la configuración del cliente (DEC-059). Usa las mismas
 * propiedades que {@link FabricaServicio}: {@code radiodiagnostico.modo}, {@code .host} y
 * {@code .puerto}.
 */
public final class FabricaServicioCopiasSeguridad {

    private FabricaServicioCopiasSeguridad() {
    }

    /**
     * @throws IllegalArgumentException si el modo o el puerto no son válidos
     */
    public static ServicioCopiasSeguridad crear(UnaryOperator<String> propiedades) {
        String modo = valor(propiedades, FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_SOCKET);
        if (FabricaServicio.MODO_MEMORIA.equals(modo)) {
            return ServicioCopiasSeguridadEnMemoria.conDatosDeEjemplo();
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
        return new ServicioCopiasSeguridadSocket(host, puerto);
    }

    private static String valor(UnaryOperator<String> propiedades, String clave, String porDefecto) {
        String valor = propiedades.apply(clave);
        return valor == null || valor.isBlank() ? porDefecto : valor.strip();
    }
}
