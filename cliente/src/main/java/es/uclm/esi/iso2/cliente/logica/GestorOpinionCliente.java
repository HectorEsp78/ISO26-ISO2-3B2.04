package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioOpinion;
import es.uclm.esi.iso2.cliente.servicio.ServicioOpinion;
import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.dominio.ValidadorOpinion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Clase de control del cliente para CU04 «Registrar incidencias y encuestas».
 *
 * <p>Valida lo que escribe el paciente antes de enviarlo (con las mismas reglas que el servidor,
 * {@link ValidadorOpinion}), llama al {@link ServicioOpinion} y traduce el resultado a mensajes.
 * La pantalla JavaFX solo muestra lo que devuelve esta clase (DEC-059 y DEC-060).</p>
 */
public class GestorOpinionCliente {

    private final ServicioOpinion servicio;

    public GestorOpinionCliente(ServicioOpinion servicio) {
        this.servicio = servicio;
    }

    /** Flujo 6.1: pruebas realizadas del paciente; avisa si no tiene ninguna. */
    public ResultadoOpinion<List<PruebaValorable>> pruebasValorables(String dni) {
        Optional<ErrorCampo> errorDni = ValidadorOpinion.validarDni(dni);
        if (errorDni.isPresent()) {
            return errorDeValidacion(errorDni.get());
        }
        return llamar(() -> servicio.pruebasValorables(Paciente.normalizarDni(dni)),
                l -> l.isEmpty() ? MensajesOpinion.SIN_PRUEBAS : "");
    }

    /**
     * Flujo 6.2: registra una incidencia.
     *
     * @param prueba prueba elegida, o {@code null} si es sobre el servicio en general
     */
    public ResultadoOpinion<IncidenciaPaciente> registrarIncidencia(String dni, CategoriaIncidencia categoria,
            PruebaValorable prueba, String descripcion) {
        Optional<ErrorCampo> error = ValidadorOpinion.validarDni(dni);
        if (error.isEmpty()) {
            error = ValidadorOpinion.validarIncidencia(categoria, descripcion);
        }
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        Long idPrueba = prueba == null ? null : prueba.idPrueba();
        return llamar(() -> servicio.registrarIncidencia(Paciente.normalizarDni(dni), categoria, idPrueba,
                descripcion.strip()), i -> MensajesOpinion.INCIDENCIA_REGISTRADA);
    }

    /**
     * Flujo 6.3: registra la encuesta de una prueba.
     *
     * @param prueba prueba elegida, o {@code null} si no ha elegido ninguna
     */
    public ResultadoOpinion<EncuestaSatisfaccion> registrarEncuesta(String dni, PruebaValorable prueba,
            Integer trato, Integer espera, Integer instalaciones, String comentario) {
        Optional<ErrorCampo> error = ValidadorOpinion.validarDni(dni);
        if (error.isEmpty() && prueba == null) {
            error = Optional.of(new ErrorCampo(
                    ProtocoloOpinion.CAMPO_ID_PRUEBA, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (error.isEmpty()) {
            error = ValidadorOpinion.validarEncuesta(trato, espera, instalaciones, comentario);
        }
        if (error.isPresent()) {
            return errorDeValidacion(error.get());
        }
        String texto = comentario == null ? "" : comentario.strip();
        return llamar(() -> servicio.registrarEncuesta(Paciente.normalizarDni(dni), prueba.idPrueba(), trato, espera,
                instalaciones, texto), e -> MensajesOpinion.ENCUESTA_REGISTRADA);
    }

    // ---- Auxiliares ----

    private <T> ResultadoOpinion<T> llamar(Supplier<T> operacion, Function<T, String> mensajeExito) {
        try {
            T resultado = operacion.get();
            return ResultadoOpinion.correcto(resultado, mensajeExito.apply(resultado));
        } catch (ExcepcionServicioOpinion e) {
            if (e.codigo() == CodigoError.SIN_CONEXION) {
                return ResultadoOpinion.sinConexion(MensajesOpinion.mensaje(e.codigo(), null));
            }
            boolean deCampo = e.codigo() == CodigoError.CAMPO_OBLIGATORIO || e.codigo() == CodigoError.CAMPO_NO_VALIDO;
            String campo = deCampo ? e.detalle() : null;
            return ResultadoOpinion.error(MensajesOpinion.mensaje(e.codigo(), campo), campo);
        }
    }

    private static <T> ResultadoOpinion<T> errorDeValidacion(ErrorCampo error) {
        return ResultadoOpinion.error(MensajesOpinion.mensaje(error.codigo(), error.campo()), error.campo());
    }
}
