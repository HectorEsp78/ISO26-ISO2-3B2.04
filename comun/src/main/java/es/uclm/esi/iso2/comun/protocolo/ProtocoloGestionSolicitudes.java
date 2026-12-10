package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.Solicitud;

import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones del protocolo de CU08 (DEC-109 y DEC-124). Usa el mismo formato, escape y puerto que
 * {@link Protocolo} (DEC-057).
 *
 * <p>La búsqueda de solicitudes reutiliza {@link ProtocoloSolicitudes#BUSCAR_SOLICITUDES} de CU06
 * (DEC-083). La solicitud viaja con los 10 campos de {@link ProtocoloSolicitudes} y la cita con los
 * 9 de {@link ProtocoloCitas}. Los errores se envían con
 * {@link ProtocoloSolicitudes#respuestaError(CodigoError, String)}.</p>
 *
 * <ul>
 *   <li>{@code OBTENER_DETALLE_SOLICITUD;idMedico;idSolicitud} responde
 *       {@code OK;<solicitud>;nombreTipoPrueba;n;[<cita>;nombreRecurso]}, donde {@code n} es
 *       {@code 0} si la solicitud no tiene cita y {@code 1} si la tiene; solo en este caso siguen
 *       la cita y el nombre del recurso.</li>
 *   <li>{@code CANCELAR_SOLICITUD;idMedico;idSolicitud} responde {@code OK;<solicitud>} con la
 *       solicitud ya {@code CANCELADA}.</li>
 * </ul>
 */
public final class ProtocoloGestionSolicitudes {

    public static final String OBTENER_DETALLE_SOLICITUD = "OBTENER_DETALLE_SOLICITUD";
    public static final String CANCELAR_SOLICITUD = "CANCELAR_SOLICITUD";

    /** Motivo con el que se cancela la cita de una solicitud {@code CITADA} (RN-04, DEC-109). */
    public static final String MOTIVO_CANCELACION = "Solicitud cancelada por el médico";

    /** Número de campos de las dos peticiones, contando el nombre de la operación. */
    public static final int CAMPOS_PETICION = 3;
    /** Campos del detalle sin cita: solicitud, nombre del tipo y {@code n}. */
    public static final int CAMPOS_DETALLE_SIN_CITA = ProtocoloSolicitudes.CAMPOS_SOLICITUD + 2;
    /** Campos del detalle con cita: los anteriores, la cita y el nombre del recurso. */
    public static final int CAMPOS_DETALLE_CON_CITA = CAMPOS_DETALLE_SIN_CITA + ProtocoloCitas.CAMPOS_CITA + 1;

    private static final String SIN_CITA = "0";
    private static final String CON_CITA = "1";

    private ProtocoloGestionSolicitudes() {
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionDetalle(String idMedico, long idSolicitud) {
        return Protocolo.componer(OBTENER_DETALLE_SOLICITUD, texto(idMedico), String.valueOf(idSolicitud));
    }

    public static String peticionCancelar(String idMedico, long idSolicitud) {
        return Protocolo.componer(CANCELAR_SOLICITUD, texto(idMedico), String.valueOf(idSolicitud));
    }

    // ---- Respuestas (las usa el servidor) ----

    /** {@code OK;<solicitud>;nombreTipoPrueba;n;[<cita>;nombreRecurso]}. */
    public static String respuestaDetalle(DetalleSolicitud detalle) {
        List<String> campos = new ArrayList<>(1 + CAMPOS_DETALLE_CON_CITA);
        campos.add(Protocolo.OK);
        campos.addAll(ProtocoloSolicitudes.camposSolicitud(detalle.solicitud()));
        campos.add(detalle.nombreTipoPrueba());
        if (detalle.tieneCita()) {
            campos.add(CON_CITA);
            campos.addAll(ProtocoloCitas.camposCita(detalle.cita()));
            campos.add(detalle.nombreRecurso());
        } else {
            campos.add(SIN_CITA);
        }
        return Protocolo.componer(campos);
    }

    // ---- Lectura (la usa el cliente) ----

    /**
     * Detalle de una respuesta de {@link #OBTENER_DETALLE_SOLICITUD} (los campos que siguen a
     * {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra con {@code n} o algún campo
     *                                  no tiene el formato correcto
     */
    public static DetalleSolicitud detalleDesdeCampos(List<String> campos) {
        if (campos.size() < CAMPOS_DETALLE_SIN_CITA) {
            throw new IllegalArgumentException("Faltan campos del detalle de la solicitud");
        }
        Solicitud solicitud = ProtocoloSolicitudes.solicitudDesdeCampos(campos, 0);
        String nombreTipo = campos.get(ProtocoloSolicitudes.CAMPOS_SOLICITUD);
        String n = campos.get(ProtocoloSolicitudes.CAMPOS_SOLICITUD + 1);
        if (SIN_CITA.equals(n) && campos.size() == CAMPOS_DETALLE_SIN_CITA) {
            return DetalleSolicitud.sinCita(solicitud, nombreTipo);
        }
        if (CON_CITA.equals(n) && campos.size() == CAMPOS_DETALLE_CON_CITA) {
            Cita cita = ProtocoloCitas.citaDesdeCampos(campos, CAMPOS_DETALLE_SIN_CITA);
            return new DetalleSolicitud(solicitud, nombreTipo, cita, campos.get(CAMPOS_DETALLE_CON_CITA - 1));
        }
        throw new IllegalArgumentException("El número de campos no coincide con el de citas del detalle");
    }

    // ---- Privado ----

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }
}
