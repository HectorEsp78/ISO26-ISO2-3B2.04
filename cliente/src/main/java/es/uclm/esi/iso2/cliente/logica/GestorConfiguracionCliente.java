package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioConfiguracion;
import es.uclm.esi.iso2.cliente.servicio.ServicioConfiguracion;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.dominio.ValidadorHorario;
import es.uclm.esi.iso2.comun.dominio.ValidadorTipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU17 «Configurar parámetros del sistema».
 *
 * <p>Convierte lo que escribe el administrador (textos) en datos, los valida antes de enviarlos con
 * las mismas reglas que el servidor ({@link ValidadorTipoPrueba} y {@link ValidadorHorario}), llama al
 * {@link ServicioConfiguracion} y traduce el resultado a mensajes. La pantalla JavaFX solo muestra lo
 * que devuelve esta clase (DEC-059 y DEC-060).</p>
 */
public class GestorConfiguracionCliente {

    private final ServicioConfiguracion servicio;

    public GestorConfiguracionCliente(ServicioConfiguracion servicio) {
        this.servicio = servicio;
    }

    // ---- Tipos de prueba ----

    /** Todos los tipos de prueba, activos o no; avisa si no hay ninguno. */
    public ResultadoConfiguracion<List<TipoPrueba>> tiposPrueba() {
        return llamar(servicio::tiposPrueba, l -> l.isEmpty() ? MensajesConfiguracion.SIN_TIPOS : "");
    }

    /**
     * Da de alta un tipo de prueba.
     *
     * @param duracion minutos, escritos por el administrador
     */
    public ResultadoConfiguracion<TipoPrueba> crearTipo(String nombre, String duracion, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento) {
        Integer minutos = entero(duracion);
        Optional<ErrorCampo> error = validarDatos(nombre, duracion, minutos, preparacion);
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        return llamar(() -> servicio.crearTipo(nombre.strip(), minutos, preparacion == null ? "" : preparacion.strip(),
                requiereContraste, requiereConsentimiento), t -> MensajesConfiguracion.TIPO_CREADO);
    }

    /**
     * Cambia los datos de un tipo de prueba.
     *
     * @param tipo tipo elegido en la tabla, o {@code null} si no se ha elegido ninguno
     */
    public ResultadoConfiguracion<TipoPrueba> modificarTipo(TipoPrueba tipo, String nombre, String duracion,
            String preparacion, boolean requiereContraste, boolean requiereConsentimiento) {
        Integer minutos = entero(duracion);
        Optional<ErrorCampo> error = tipo == null
                ? Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_ID_TIPO, CodigoError.CAMPO_OBLIGATORIO))
                : validarDatos(nombre, duracion, minutos, preparacion);
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        return llamar(() -> servicio.modificarTipo(tipo.id(), nombre.strip(), minutos,
                preparacion == null ? "" : preparacion.strip(), requiereContraste, requiereConsentimiento),
                t -> MensajesConfiguracion.TIPO_MODIFICADO);
    }

    /**
     * Activa o desactiva un tipo de prueba.
     *
     * @param tipo tipo elegido en la tabla, o {@code null} si no se ha elegido ninguno
     */
    public ResultadoConfiguracion<TipoPrueba> cambiarEstado(TipoPrueba tipo, boolean activo) {
        if (tipo == null) {
            return errorDeValidacion(new ErrorCampo(ProtocoloConfiguracion.CAMPO_ID_TIPO, CodigoError.CAMPO_OBLIGATORIO));
        }
        return llamar(() -> servicio.cambiarEstadoTipo(tipo.id(), activo),
                t -> activo ? MensajesConfiguracion.TIPO_ACTIVADO : MensajesConfiguracion.TIPO_DESACTIVADO);
    }

    // ---- Horario ----

    /** El horario completo del centro. */
    public ResultadoConfiguracion<List<TramoSemanal>> horario() {
        return llamar(servicio::horario, h -> "");
    }

    /**
     * Guarda los tramos de un día.
     *
     * @param dia   día elegido, de 1 (lunes) a 7 (domingo), o {@code null}
     * @param tramos tramos escritos como {@code 08:00-14:00, 16:00-20:00}; vacío o «cerrado» cierra el día
     */
    public ResultadoConfiguracion<List<TramoSemanal>> guardarHorarioDia(Integer dia, String tramos) {
        Optional<ErrorCampo> errorDia = ValidadorHorario.validarDia(dia);
        if (errorDia.isPresent()) {
            return errorDeValidacion(errorDia.get());
        }
        List<TramoHorario> lista;
        try {
            lista = FormatosConfiguracion.textoATramos(tramos);
        } catch (IllegalArgumentException e) {
            return errorDeValidacion(new ErrorCampo(ProtocoloConfiguracion.CAMPO_TRAMOS, CodigoError.CAMPO_NO_VALIDO));
        }
        Optional<ErrorCampo> error = ValidadorHorario.validarTramos(lista);
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        return llamar(() -> servicio.guardarHorarioDia(dia, lista),
                h -> MensajesConfiguracion.horarioGuardado(dia, lista.isEmpty()));
    }

    // ---- Auxiliares ----

    /** Número escrito por el administrador, o {@code null} si está vacío o no es un entero. */
    private static Integer entero(String texto) {
        try {
            return texto == null ? null : Integer.valueOf(texto.strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Una duración escrita pero que no es un número es «no válida»; vacía es «obligatoria». */
    private static Optional<ErrorCampo> validarDatos(String nombre, String duracionEscrita, Integer minutos,
            String preparacion) {
        Optional<ErrorCampo> error = ValidadorTipoPrueba.validarNombre(nombre);
        if (error.isPresent()) {
            return error;
        }
        boolean escrita = duracionEscrita != null && !duracionEscrita.isBlank();
        if (escrita && minutos == null) {
            return Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_DURACION, CodigoError.CAMPO_NO_VALIDO));
        }
        return ValidadorTipoPrueba.validarDatos(nombre, minutos, preparacion);
    }

    private <T> ResultadoConfiguracion<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoConfiguracion.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioConfiguracion e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoConfiguracion.sinConexion(MensajesConfiguracion.mensaje(e.codigo(), null));
            }
            String campo = campoAfectado(e.codigo(), e.detalle());
            return ResultadoConfiguracion.error(MensajesConfiguracion.mensaje(e.codigo(), campo), campo);
        }
    }

    /** Campo de la pantalla que hay que señalar: el que indica el servidor o el que corresponde al error. */
    private static String campoAfectado(CodigoError codigo, String detalle) {
        return switch (codigo) {
            case CAMPO_OBLIGATORIO, CAMPO_NO_VALIDO -> detalle;
            case TIPO_PRUEBA_DUPLICADO -> ProtocoloConfiguracion.CAMPO_NOMBRE;
            case HORARIO_SOLAPADO -> ProtocoloConfiguracion.CAMPO_TRAMOS;
            default -> null;
        };
    }

    private static <T> ResultadoConfiguracion<T> errorDeValidacion(ErrorCampo error) {
        return ResultadoConfiguracion.error(MensajesConfiguracion.mensaje(error.codigo(), error.campo()), error.campo());
    }
}
