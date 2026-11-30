package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.util.function.UnaryOperator;

/**
 * Crea el servicio de informes según la configuración (DEC-073), con las mismas propiedades que
 * {@link FabricaServicio}:
 *
 * <ul>
 *   <li>{@code radiodiagnostico.modo}: {@code socket} (por defecto) o {@code memoria}.</li>
 *   <li>{@code radiodiagnostico.host}: por defecto {@code localhost}.</li>
 *   <li>{@code radiodiagnostico.puerto}: por defecto {@value Protocolo#PUERTO_POR_DEFECTO}.</li>
 *   <li>{@code radiodiagnostico.medico}: identificador provisional del médico (DEC-072), por
 *       defecto {@value #MEDICO_POR_DEFECTO}. Lo sustituirá CU23 (autenticación).</li>
 * </ul>
 */
public final class FabricaServicioInformes {

    public static final String PROPIEDAD_MEDICO = "radiodiagnostico.medico";
    public static final String MEDICO_POR_DEFECTO = "MEDICO1";

    private FabricaServicioInformes() {
    }

    /**
     * Crea el servicio leyendo la configuración con la función indicada (normalmente
     * {@code System::getProperty}).
     *
     * @throws IllegalArgumentException si el modo o el puerto no son válidos
     */
    public static ServicioInformes crear(UnaryOperator<String> propiedades) {
        String modo = valor(propiedades, FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_SOCKET);
        String medico = valor(propiedades, PROPIEDAD_MEDICO, MEDICO_POR_DEFECTO);
        if (FabricaServicio.MODO_MEMORIA.equals(modo)) {
            return ServicioInformesEnMemoria.conDatosDeEjemplo(medico);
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
        return new ServicioInformesSocket(host, puerto, medico);
    }

    private static String valor(UnaryOperator<String> propiedades, String clave, String porDefecto) {
        String valor = propiedades.apply(clave);
        return valor == null || valor.isBlank() ? porDefecto : valor.strip();
    }
}
