package es.uclm.esi.iso2.servidor.opiniones;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.dominio.ValidadorOpinion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.citas.ComprobacionPaciente;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Reglas de CU04 «Registrar incidencias y encuestas» (DEC-137 a DEC-141).
 *
 * <p>En cada operación se validan primero los datos (DNI/NIE, categoría, descripción, valoraciones),
 * después se comprueba con CU12 que el paciente existe y está activo (la misma comprobación que usa
 * CU13, DEC-064) y por último, si hay una prueba, que sea una prueba realizada del propio paciente.
 * Ese orden es el del flujo, y evita que un dato mal escrito dé un error de otra cosa (NC-CU03-01).</p>
 */
public class OpinionService implements IOpinionService {

    private final OpinionDAO dao;
    private final ComprobacionPaciente pacientes;
    private final Clock reloj;

    public OpinionService(OpinionDAO dao, ComprobacionPaciente pacientes, Clock reloj) {
        this.dao = dao;
        this.pacientes = pacientes;
        this.reloj = reloj;
    }

    @Override
    public List<PruebaValorable> listarPruebasValorables(String dni) {
        String paciente = pacienteActivo(dni);
        return dao.pruebasDelPaciente(paciente);
    }

    @Override
    public IncidenciaPaciente registrarIncidencia(String dni, CategoriaIncidencia categoria, Long idPrueba,
            String descripcion) {
        comprobar(ValidadorOpinion.validarDni(dni));
        comprobar(ValidadorOpinion.validarIncidencia(categoria, descripcion));
        String paciente = pacienteActivo(dni);
        if (idPrueba != null) {
            exigirPruebaPropia(paciente, idPrueba);
        }
        return dao.guardarIncidencia(paciente, categoria, idPrueba, descripcion.strip(), ahora());
    }

    @Override
    public EncuestaSatisfaccion registrarEncuesta(String dni, long idPrueba, Integer trato, Integer espera,
            Integer instalaciones, String comentario) {
        comprobar(ValidadorOpinion.validarDni(dni));
        comprobar(ValidadorOpinion.validarEncuesta(trato, espera, instalaciones, comentario));
        String paciente = pacienteActivo(dni);
        exigirPruebaPropia(paciente, idPrueba);
        if (dao.existeEncuesta(idPrueba)) {
            throw new OpinionException(CodigoError.ENCUESTA_YA_EXISTE);
        }
        return dao.guardarEncuesta(paciente, idPrueba, trato, espera, instalaciones,
                comentario == null ? "" : comentario.strip(), ahora());
    }

    // ---- Auxiliares ----

    /**
     * Valida el DNI/NIE y comprueba que el paciente existe y no está de baja.
     *
     * @return el DNI/NIE normalizado
     */
    private String pacienteActivo(String dni) {
        comprobar(ValidadorOpinion.validarDni(dni));
        String normalizado = Paciente.normalizarDni(dni);
        EstadoPaciente estado;
        try {
            estado = pacientes.comprobar(normalizado);
        } catch (PacienteException e) {
            throw new OpinionException(e.codigo());
        }
        if (estado == EstadoPaciente.BAJA) {
            throw new OpinionException(CodigoError.PACIENTE_DE_BAJA);
        }
        return normalizado;
    }

    /** La prueba existe, está realizada y es del paciente; si no, el mismo error para las tres cosas (DEC-102). */
    private void exigirPruebaPropia(String paciente, long idPrueba) {
        if (!dao.esPruebaRealizadaDe(paciente, idPrueba)) {
            throw new OpinionException(CodigoError.PRUEBA_NO_ENCONTRADA);
        }
    }

    /** Momento actual del servidor, sin fracciones de segundo (es lo que viaja en el protocolo). */
    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
    }

    private static void comprobar(Optional<ErrorCampo> error) {
        error.ifPresent(e -> {
            throw new OpinionException(e.codigo(), e.campo());
        });
    }
}
