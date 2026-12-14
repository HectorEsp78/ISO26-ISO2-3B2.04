package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/** Mensajes de CU24 para el administrador (apartado 3 del diseño). */
public final class MensajesCopiasSeguridad {

    public static final String SIN_COPIAS = "Todavía no hay copias de seguridad.";
    public static final String COPIA_EN_CURSO = "Ya hay una copia de seguridad en curso. Espere a que termine.";
    public static final String CREANDO = "Creando la copia de seguridad… Puede tardar unos minutos.";

    public static final String COPIA_FALLIDA = "No se ha podido crear la copia.";

    private static final String NO_CREADA = "No se ha podido crear la copia: ";

    private MensajesCopiasSeguridad() {
    }

    /** «Copia creada: <i>nombre</i> (<i>tamaño</i>)». */
    public static String copiaCreada(CopiaSeguridad copia) {
        return "Copia creada: " + copia.nombre() + " (" + FormatosCopiasSeguridad.tamano(copia.tamano()) + ")";
    }

    /** Recuento de copias para la barra de mensajes. */
    public static String recuento(int copias) {
        return copias == 1 ? "1 copia de seguridad." : copias + " copias de seguridad.";
    }

    /**
     * Mensaje de un código de error.
     *
     * @param motivo por qué ha fallado la copia (con {@link CodigoError#COPIA_FALLIDA}); puede ser {@code null}
     */
    public static String mensaje(CodigoError codigo, MotivoFalloCopia motivo) {
        return switch (codigo) {
            case COPIA_EN_CURSO -> COPIA_EN_CURSO;
            case COPIA_FALLIDA -> motivo == null ? COPIA_FALLIDA : NO_CREADA + causa(motivo);
            // La sesión caducada (CU23) tiene su propio mensaje; el resto, el mensaje común de errores.
            default -> MensajesAcceso.mensaje(codigo, null);
        };
    }

    private static String causa(MotivoFalloCopia motivo) {
        return switch (motivo) {
            case HERRAMIENTA_NO_DISPONIBLE -> "la herramienta mysqldump no está disponible en el servidor. "
                    + "Revise radiodiagnostico.copias.mysqldump.";
            case DESTINO_NO_ESCRIBIBLE -> "el servidor no puede escribir en su carpeta de copias.";
            case VOLCADO_FALLIDO -> "el volcado de la base de datos ha fallado. Consulte el registro del servidor.";
            case TIEMPO_AGOTADO -> "el volcado ha superado el tiempo máximo de 10 minutos.";
        };
    }
}
