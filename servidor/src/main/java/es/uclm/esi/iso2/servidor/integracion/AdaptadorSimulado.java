package es.uclm.esi.iso2.servidor.integracion;

import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;

import java.net.URI;
import java.util.Locale;

/**
 * Sistema hospitalario externo simulado (DEC-155): no abre ninguna conexión de red.
 *
 * <p>Responde bien a cualquier dirección salvo a las de los dominios reservados {@code .invalid} (RFC
 * 6761), que nunca existen: así se puede probar a propósito una conexión que falla. Es lo que pide el
 * plan para la It22 (pruebas contra un sistema externo simulado) y lo mismo que se hizo con el servicio
 * de notificaciones de CU02 (DEC-104).</p>
 */
public class AdaptadorSimulado implements IAdaptadorSistemaExterno {

    /** Dominio reservado que el simulador trata como un sistema que no responde. */
    public static final String DOMINIO_QUE_FALLA = ".invalid";

    private final TipoSistemaExterno tipo;

    public AdaptadorSimulado(TipoSistemaExterno tipo) {
        this.tipo = tipo;
    }

    @Override
    public TipoSistemaExterno tipo() {
        return tipo;
    }

    @Override
    public RespuestaAdaptador comprobarConexion(String direccion) {
        String servidor = URI.create(direccion).getHost().toLowerCase(Locale.ROOT);
        if (servidor.endsWith(DOMINIO_QUE_FALLA)) {
            return new RespuestaAdaptador(false, "El sistema " + tipo.descripcion() + " de " + servidor
                    + " no responde (sistema simulado).");
        }
        return new RespuestaAdaptador(true, "El sistema " + tipo.descripcion() + " de " + servidor
                + " responde con " + tipo.estandar() + " (sistema simulado).");
    }
}
