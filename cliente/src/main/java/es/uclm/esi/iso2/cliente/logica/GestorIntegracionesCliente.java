package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioIntegracion;
import es.uclm.esi.iso2.cliente.servicio.ServicioIntegracion;
import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.dominio.ValidadorSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU20 «Integrar sistemas hospitalarios».
 *
 * <p>Valida lo que escribe el administrador antes de enviarlo, con las mismas reglas que el servidor
 * ({@link ValidadorSistemaExterno}), llama al {@link ServicioIntegracion} y traduce el resultado a
 * mensajes. La pantalla JavaFX solo muestra lo que devuelve esta clase (DEC-059 y DEC-060).</p>
 */
public class GestorIntegracionesCliente {

    private final ServicioIntegracion servicio;

    public GestorIntegracionesCliente(ServicioIntegracion servicio) {
        this.servicio = servicio;
    }

    /** Todos los sistemas externos, activos o no; avisa si no hay ninguno. */
    public ResultadoIntegracion<List<SistemaExterno>> sistemas() {
        return llamar(servicio::sistemas, l -> l.isEmpty() ? MensajesIntegracion.SIN_SISTEMAS : "");
    }

    /** Da de alta un sistema externo. */
    public ResultadoIntegracion<SistemaExterno> crear(String nombre, TipoSistemaExterno tipo, String direccion) {
        Optional<ErrorCampo> error = ValidadorSistemaExterno.validarDatos(nombre, tipo, direccion);
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        return llamar(() -> servicio.crear(nombre.strip(), tipo, direccion.strip()),
                s -> MensajesIntegracion.SISTEMA_CREADO);
    }

    /**
     * Cambia los datos de un sistema externo.
     *
     * @param sistema sistema elegido en la tabla, o {@code null} si no se ha elegido ninguno
     */
    public ResultadoIntegracion<SistemaExterno> modificar(SistemaExterno sistema, String nombre,
            TipoSistemaExterno tipo, String direccion) {
        Optional<ErrorCampo> error = sistema == null
                ? Optional.of(new ErrorCampo(ProtocoloIntegracion.CAMPO_ID, CodigoError.CAMPO_OBLIGATORIO))
                : ValidadorSistemaExterno.validarDatos(nombre, tipo, direccion);
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        return llamar(() -> servicio.modificar(sistema.id(), nombre.strip(), tipo, direccion.strip()),
                s -> s.estadoConexion() == EstadoConexion.SIN_PROBAR && sistema.estadoConexion() != EstadoConexion.SIN_PROBAR
                        ? MensajesIntegracion.SISTEMA_MODIFICADO_SIN_PROBAR
                        : MensajesIntegracion.SISTEMA_MODIFICADO);
    }

    /**
     * Activa o desactiva un sistema externo.
     *
     * @param sistema sistema elegido en la tabla, o {@code null} si no se ha elegido ninguno
     */
    public ResultadoIntegracion<SistemaExterno> cambiarEstado(SistemaExterno sistema, boolean activo) {
        if (sistema == null) {
            return errorDeValidacion(new ErrorCampo(ProtocoloIntegracion.CAMPO_ID, CodigoError.CAMPO_OBLIGATORIO));
        }
        return llamar(() -> servicio.cambiarEstado(sistema.id(), activo),
                s -> activo ? MensajesIntegracion.SISTEMA_ACTIVADO : MensajesIntegracion.SISTEMA_DESACTIVADO);
    }

    /**
     * Prueba la conexión con un sistema externo. Que el sistema no responda no es un error de la
     * operación: el resultado es correcto y el mensaje dice que la conexión ha fallado.
     *
     * @param sistema sistema elegido en la tabla, o {@code null} si no se ha elegido ninguno
     */
    public ResultadoIntegracion<PruebaConexion> probarConexion(SistemaExterno sistema) {
        if (sistema == null) {
            return errorDeValidacion(new ErrorCampo(ProtocoloIntegracion.CAMPO_ID, CodigoError.CAMPO_OBLIGATORIO));
        }
        return llamar(() -> servicio.probarConexion(sistema.id()),
                p -> MensajesIntegracion.resultadoPrueba(p.correcta(), p.mensaje()));
    }

    // ---- Auxiliares ----

    private <T> ResultadoIntegracion<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoIntegracion.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioIntegracion e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoIntegracion.sinConexion(MensajesIntegracion.mensaje(e.codigo(), null));
            }
            String campo = campoAfectado(e.codigo(), e.detalle());
            return ResultadoIntegracion.error(MensajesIntegracion.mensaje(e.codigo(), campo), campo);
        }
    }

    /** Campo de la pantalla que hay que señalar: el que indica el servidor o el que corresponde al error. */
    private static String campoAfectado(CodigoError codigo, String detalle) {
        return switch (codigo) {
            case CAMPO_OBLIGATORIO, CAMPO_NO_VALIDO -> detalle;
            case SISTEMA_EXTERNO_DUPLICADO -> ProtocoloIntegracion.CAMPO_NOMBRE;
            case SISTEMA_EXTERNO_NO_ENCONTRADO, SISTEMA_EXTERNO_INACTIVO -> ProtocoloIntegracion.CAMPO_ID;
            default -> null;
        };
    }

    private static <T> ResultadoIntegracion<T> errorDeValidacion(ErrorCampo error) {
        return ResultadoIntegracion.error(MensajesIntegracion.mensaje(error.codigo(), error.campo()), error.campo());
    }
}
