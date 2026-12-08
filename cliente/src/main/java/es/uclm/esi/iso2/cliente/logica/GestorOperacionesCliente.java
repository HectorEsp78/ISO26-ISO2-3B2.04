package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioOperaciones;
import es.uclm.esi.iso2.cliente.servicio.ServicioOperaciones;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.dominio.ValidadorOperacionEnCurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU22 «Guardar estado de operaciones en curso».
 *
 * <p>Llama al {@link ServicioOperaciones} con la identificación provisional del usuario (DEC-111) y
 * traduce el resultado a mensajes. Antes de guardar comprueba la forma de los datos con el mismo
 * validador que el servidor (DEC-055); su contenido no se comprueba hasta confirmar (DEC-113). La
 * pantalla JavaFX solo muestra lo que devuelve esta clase (DEC-059 y DEC-060).</p>
 */
public class GestorOperacionesCliente {

    private final ServicioOperaciones servicio;
    private final String idUsuario;

    /**
     * @param idUsuario identificación provisional del usuario que usa el cliente
     */
    public GestorOperacionesCliente(ServicioOperaciones servicio, String idUsuario) {
        this.servicio = servicio;
        this.idUsuario = idUsuario == null ? "" : idUsuario.strip();
    }

    /** Usuario con el que se guardan y se buscan las operaciones. */
    public String idUsuario() {
        return idUsuario;
    }

    /** Flujos 6.1 y 6.2: guarda los datos; con {@code id} {@code null} se crea una operación nueva. */
    public ResultadoOperaciones<OperacionEnCurso> guardar(Long id, TipoOperacion tipo, Map<String, String> datos) {
        Optional<ErrorCampo> error = ValidadorOperacionEnCurso.validarUsuario(idUsuario);
        if (error.isEmpty()) {
            error = ValidadorOperacionEnCurso.validarDatos(tipo, datos);
        }
        if (error.isPresent()) {
            return errorDeCampo(error.get());
        }
        return llamar(() -> servicio.guardar(idUsuario, id, tipo, ValidadorOperacionEnCurso.normalizar(datos)),
                o -> MensajesOperaciones.GUARDADA);
    }

    /** Flujo 6.3: operaciones en curso del usuario; {@code tipo} {@code null} las muestra todas. */
    public ResultadoOperaciones<List<ResumenOperacion>> listar(TipoOperacion tipo) {
        Optional<ErrorCampo> error = ValidadorOperacionEnCurso.validarUsuario(idUsuario);
        if (error.isPresent()) {
            return errorDeCampo(error.get());
        }
        return llamar(() -> servicio.listar(idUsuario, tipo),
                lista -> lista.isEmpty() ? MensajesOperaciones.SIN_OPERACIONES : "");
    }

    /** Flujo 6.3: recupera una operación con todos sus datos para continuarla. */
    public ResultadoOperaciones<OperacionEnCurso> recuperar(long id) {
        return conUsuario(() -> servicio.recuperar(idUsuario, id), o -> "");
    }

    /** Flujo 6.4: confirma la operación; el mensaje de éxito es lo que se hizo. */
    public ResultadoOperaciones<OperacionEnCurso> confirmar(long id) {
        return conUsuario(() -> servicio.confirmar(idUsuario, id), OperacionEnCurso::resultado);
    }

    /** Flujo 6.5: descarta la operación. */
    public ResultadoOperaciones<OperacionEnCurso> descartar(long id) {
        return conUsuario(() -> servicio.descartar(idUsuario, id), o -> MensajesOperaciones.DESCARTADA);
    }

    // ---- Auxiliares ----

    private <T> ResultadoOperaciones<T> conUsuario(Supplier<T> operacion, Function<T, String> mensajeExito) {
        Optional<ErrorCampo> error = ValidadorOperacionEnCurso.validarUsuario(idUsuario);
        if (error.isPresent()) {
            return errorDeCampo(error.get());
        }
        return llamar(operacion, mensajeExito);
    }

    private <T> ResultadoOperaciones<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoOperaciones.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioOperaciones e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoOperaciones.sinConexion(MensajesOperaciones.mensaje(e.codigo(), null));
            }
            return ResultadoOperaciones.error(MensajesOperaciones.mensaje(e.codigo(), e.detalle()),
                    MensajesOperaciones.campoAfectado(e.codigo(), e.detalle()));
        }
    }

    private static <T> ResultadoOperaciones<T> errorDeCampo(ErrorCampo error) {
        return ResultadoOperaciones.error(MensajesOperaciones.mensaje(error.codigo(), error.campo()),
                MensajesOperaciones.campoAfectado(error.codigo(), error.campo()));
    }
}
