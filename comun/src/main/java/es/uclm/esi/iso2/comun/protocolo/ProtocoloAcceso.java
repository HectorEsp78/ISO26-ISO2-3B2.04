package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.DatosAcceso;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;

import java.util.List;

/**
 * Operaciones y mensajes de CU23 «Autenticarse» (DEC-162), con el formato de DEC-057: campos
 * separados por «;» y escapados con {@link Protocolo}.
 *
 * <ul>
 *   <li>{@code INICIAR_SESION;identificador;contrasena} responde {@code OK;token;idUsuario;rol}.</li>
 *   <li>{@code CERRAR_SESION;token} responde {@code OK}, exista o no la sesión.</li>
 *   <li>El resto de operaciones viajan dentro de un sobre: {@code SESION;token;OPERACION;a;b}. El
 *       servidor lo quita y la operación recibe los mismos campos que sin él.</li>
 * </ul>
 */
public final class ProtocoloAcceso {

    public static final String INICIAR_SESION = "INICIAR_SESION";
    public static final String CERRAR_SESION = "CERRAR_SESION";
    /** Primer campo del sobre que lleva el token de la sesión. */
    public static final String SESION = "SESION";

    /** Campos de una sesión: {@code token;idUsuario;rol}. */
    public static final int CAMPOS_SESION = 3;

    public static final String CAMPO_IDENTIFICADOR = "identificador";
    public static final String CAMPO_CONTRASENA = "contrasena";

    private ProtocoloAcceso() {
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionIniciar(DatosAcceso datos) {
        return Protocolo.componer(INICIAR_SESION, datos.identificador(), datos.contrasena());
    }

    public static String peticionCerrar(String token) {
        return Protocolo.componer(CERRAR_SESION, token);
    }

    /** Mete una petición ya compuesta en el sobre de la sesión: {@code SESION;token;<petición>}. */
    public static String envolver(String token, String peticion) {
        return Protocolo.componer(SESION, token) + ";" + peticion;
    }

    // ---- Respuestas ----

    /** {@code OK;token;idUsuario;rol}. */
    public static String respuestaSesion(Sesion sesion) {
        return Protocolo.componer(Protocolo.OK, sesion.token(), sesion.idUsuario(), sesion.rol().name());
    }

    /**
     * Lee los datos de una respuesta correcta ({@link Respuesta#datos()}).
     *
     * @throws IllegalArgumentException si no son tres campos o el rol no existe
     */
    public static Sesion sesionDesdeCampos(List<String> campos) {
        if (campos.size() != CAMPOS_SESION) {
            throw new IllegalArgumentException(
                    "Se esperaban " + CAMPOS_SESION + " campos y hay " + campos.size());
        }
        return new Sesion(campos.get(0), campos.get(1), Rol.valueOf(campos.get(2)));
    }
}
