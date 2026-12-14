package es.uclm.esi.iso2.servidor.copiasseguridad;

import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Error de CU24 con el código del protocolo (DEC-167): {@code COPIA_EN_CURSO}, o {@code COPIA_FALLIDA}
 * con su {@link MotivoFalloCopia}. El mensaje es para el registro del servidor y nunca lleva la
 * contraseña de la base de datos (RN-08); al cliente solo le llegan el código y el motivo.
 */
public class CopiaSeguridadException extends RuntimeException {

    private final CodigoError codigo;
    private final MotivoFalloCopia motivo;

    private CopiaSeguridadException(CodigoError codigo, MotivoFalloCopia motivo, String mensaje, Throwable causa) {
        super(mensaje, causa);
        this.codigo = codigo;
        this.motivo = motivo;
    }

    /** Ya hay otra copia en curso (RN-04). */
    public static CopiaSeguridadException enCurso() {
        return new CopiaSeguridadException(CodigoError.COPIA_EN_CURSO, null, "Ya hay una copia en curso", null);
    }

    /** La copia no se ha podido crear por el motivo indicado. */
    public static CopiaSeguridadException fallo(MotivoFalloCopia motivo, String mensaje) {
        return fallo(motivo, mensaje, null);
    }

    /** La copia no se ha podido crear por el motivo indicado, con la excepción que lo ha causado. */
    public static CopiaSeguridadException fallo(MotivoFalloCopia motivo, String mensaje, Throwable causa) {
        return new CopiaSeguridadException(CodigoError.COPIA_FALLIDA, motivo, motivo.name() + ": " + mensaje, causa);
    }

    public CodigoError codigo() {
        return codigo;
    }

    /** Motivo del fallo, o {@code null} si el código es {@code COPIA_EN_CURSO}. */
    public MotivoFalloCopia motivo() {
        return motivo;
    }
}
