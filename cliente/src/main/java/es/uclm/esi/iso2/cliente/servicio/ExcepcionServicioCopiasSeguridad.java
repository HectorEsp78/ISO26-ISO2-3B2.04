package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCopiasSeguridad;

/**
 * Error devuelto por el servicio de copias de seguridad (CU24): un error del protocolo (DEC-167) o la
 * falta de conexión con el servidor.
 */
public class ExcepcionServicioCopiasSeguridad extends RuntimeException {

    private final CodigoError codigo;
    private final MotivoFalloCopia motivo;

    public ExcepcionServicioCopiasSeguridad(CodigoError codigo) {
        this(codigo, null, null);
    }

    /**
     * @param motivo por qué ha fallado la copia (solo con {@link CodigoError#COPIA_FALLIDA}); puede ser {@code null}
     */
    public ExcepcionServicioCopiasSeguridad(CodigoError codigo, MotivoFalloCopia motivo, Throwable causa) {
        super(motivo == null ? codigo.name() : codigo.name() + " (" + motivo.name() + ")", causa);
        this.codigo = codigo;
        this.motivo = motivo;
    }

    /** Excepción a partir del código y el detalle de una respuesta de error del servidor. */
    static ExcepcionServicioCopiasSeguridad desdeRespuesta(CodigoError codigo, String detalle) {
        return new ExcepcionServicioCopiasSeguridad(codigo, ProtocoloCopiasSeguridad.motivoDesdeTexto(detalle), null);
    }

    public CodigoError codigo() {
        return codigo;
    }

    public MotivoFalloCopia motivo() {
        return motivo;
    }
}
